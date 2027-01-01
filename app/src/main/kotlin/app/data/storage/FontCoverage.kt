package io.hibihako.app.data.storage

import java.nio.ByteBuffer
import java.util.BitSet

// Paint.hasGlyph also searches system fonts. Read the primary font's own Unicode
// cmap once, so a glyph supplied by Android cannot mask the user's fallback.
internal fun primaryGlyphs(font: ByteBuffer): BitSet {
    val directory = (0 until font.u16(4)).first { font.getInt(12 + it * 16) == 0x636D6170 } // cmap
    val record = 12 + directory * 16
    val cmap = font.region(font.getInt(record + 8), font.getInt(record + 12))
    var bmp: ByteBuffer? = null
    for (i in 0 until cmap.u16(2)) {
        val entry = 4 + i * 8
        val platform = cmap.u16(entry)
        val encoding = cmap.u16(entry + 2)
        if (platform != 0 && !(platform == 3 && (encoding == 1 || encoding == 10))) continue
        val offset = cmap.getInt(entry + 4)
        when (val format = cmap.u16(offset)) {
            4 -> bmp = cmap.region(offset, cmap.u16(offset + 2))
            12, 13 -> return cmap.region(offset, cmap.getInt(offset + 4)).unicodeGroups(format)
        }
    }
    return requireNotNull(bmp).bmpSegments()
}

private fun ByteBuffer.u16(offset: Int) = getShort(offset).toInt() and 0xffff

private fun ByteBuffer.region(offset: Int, size: Int): ByteBuffer {
    require(offset >= 0 && size in 0..(limit() - offset))
    return duplicate().apply {
        position(offset)
        limit(offset + size)
    }.slice()
}

private fun ByteBuffer.unicodeGroups(format: Int): BitSet {
    val glyphs = BitSet()
    val count = getInt(12)
    require(count in 0..((limit() - 16) / 12))
    var previous = -1
    for (i in 0 until count) {
        val group = 16 + 12 * i
        val start = getInt(group)
        val end = getInt(group + 4)
        require(start > previous && end in start..Character.MAX_CODE_POINT)
        previous = end
        // Glyph zero is .notdef. Format 12 increments glyph IDs, format 13 repeats one ID.
        if (getInt(group + 8) != 0) glyphs.set(start, end + 1)
        else if (format == 12) glyphs.set(start + 1, end + 1)
    }
    return glyphs
}

private fun ByteBuffer.bmpSegments(): BitSet {
    val glyphs = BitSet()
    val count = u16(6) / 2
    var previous = -1
    for (i in 0 until count) {
        val end = u16(14 + 2 * i)
        val segment = 16 + 2 * count + 2 * i
        val start = u16(segment)
        require(start > previous && end >= start)
        previous = end
        val delta = u16(segment + 2 * count)
        val range = segment + 4 * count
        val offset = u16(range)
        for (code in start..end) {
            val id = if (offset == 0) code else u16(range + offset + 2 * (code - start))
            if (offset != 0 && id == 0) continue
            if (((id + delta) and 0xffff) != 0) glyphs.set(code)
        }
    }
    return glyphs
}
