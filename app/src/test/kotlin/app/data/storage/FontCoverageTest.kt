package io.hibihako.app.data.storage

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class FontCoverageTest {
    private fun font(vararg tables: ByteBuffer): ByteBuffer {
        val headerSize = 4 + 8 * tables.size
        val size = headerSize + tables.sumOf { it.capacity() }
        val font = ByteBuffer.allocate(28 + size)
        font.putInt(0x10000).putShort(1).position(12)
        font.putInt(0x636D6170).putInt(0).putInt(28).putInt(size)
        font.putShort(0).putShort(tables.size.toShort())
        var offset = headerSize
        for (table in tables) {
            font.putShort(3).putShort(if (table.getShort(0).toInt() == 4) 1 else 10).putInt(offset)
            font.put(28 + offset, table.array())
            offset += table.capacity()
        }
        return font
    }

    @Test
    fun formatFourHandlesDeltaAndMissingGlyphsInsideARange() {
        val bmp = ByteBuffer.allocate(46)
        listOf(
            4, 46, 0, 6, 4, 1, 2,
            57, 67, 65535, 0, // ends, padding
            48, 65, 65535, // starts
            -47, 0, 1, // deltas
            0, 4, 0, // offsets from each offset word
            11, 0, 13,
        ).forEach { bmp.putShort(it.toShort()) }
        val coverage = primaryGlyphs(font(bmp))
        assertTrue(('0'..'9').all { coverage[it.code] })
        assertTrue(coverage['A'.code] && coverage['C'.code])
        assertFalse(coverage['B'.code])
        assertFalse(coverage[65535])
        assertFalse(coverage['中'.code])
    }

    private fun group(format: Short, from: Int, to: Int, firstId: Int) =
        ByteBuffer.allocate(28).putShort(format).putShort(0).putInt(28).putInt(0)
            .putInt(1).putInt(from).putInt(to).putInt(firstId)

    @Test
    fun fullUnicodeGroupsPreserveSupplementaryCharactersAndSkipGlyphZero() {
        val coverage = primaryGlyphs(font(group(12, 0x20000, 0x20002, 0)))
        assertFalse(coverage[0x20000])
        assertTrue(coverage[0x20001] && coverage[0x20002])
        assertFalse(coverage[0x20003])
        assertTrue(primaryGlyphs(font(group(13, 0x20000, 0x20002, 0))).isEmpty)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfRangeGroupsBeforeAllocatingGlyphs() {
        primaryGlyphs(font(group(12, 65, Int.MAX_VALUE, 1)))
    }
}
