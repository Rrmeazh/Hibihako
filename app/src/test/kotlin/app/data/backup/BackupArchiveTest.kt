package io.hibihako.app.data.backup

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupArchiveTest {
    @get:Rule val temp = TemporaryFolder()

    private fun archive(vararg names: String): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            names.forEach {
                zip.putNextEntry(ZipEntry(it))
                zip.write(it.encodeToByteArray())
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    @Test
    fun stagesFilesUnderGeneratedNamesAndPreservesTheirContents() = runBlocking {
        val dir = temp.newFolder()
        val names = listOf(manifestEntry, eventsEntry, "backgrounds/42.jpg", "fonts/font-17.otf", iconEntry)
        val files = unpackBackup(archive(*names.toTypedArray()).inputStream(), dir)
        assertEquals(names.toSet(), files.keys)
        files.forEach { (name, file) ->
            assertEquals(dir, file.parentFile)
            assertTrue(file.name.startsWith("item-"))
            assertArrayEquals(name.encodeToByteArray(), file.readBytes())
        }
    }

    @Test
    fun rejectsUnexpectedPathsAndIncompleteArchives() {
        for (name in listOf("../outside", "/app-icon.png", "fonts/../font1.ttf", "fonts/font1.exe", "other.json")) {
            assertThrows(IOException::class.java) {
                runBlocking { unpackBackup(archive(name).inputStream(), temp.newFolder()) }
            }
        }
        val data = archive(manifestEntry)
        assertThrows(IOException::class.java) {
            runBlocking { unpackBackup(data.copyOf(data.size - 22).inputStream(), temp.newFolder()) }
        }
    }

    @Test
    fun estimateNeverOpensTheBinaryDataAndExportChecksItsLength() = runBlocking {
        val estimate = BackupArchive(null)
        estimate.entry("fonts/font123.ttf", 100L) { error("Should not open the font") }
        assertEquals(100L, estimate.uncompressedBytes)
        ZipOutputStream(ByteArrayOutputStream()).use { zip ->
            val backup = BackupArchive(zip)
            assertTrue(runCatching { backup.entry(iconEntry, 1L) { "abc".byteInputStream() } }.isFailure)
        }
    }

    @Test
    fun rejectsDuplicateEntryNamesAndDamagedChecksums() {
        val duplicate = archive("fonts/font1.ttf", "fonts/font2.ttf")
        val marker = "fonts/font2.ttf".encodeToByteArray()
        for (i in 0..duplicate.size - marker.size) {
            if (duplicate[i] == marker[0] && duplicate.copyOfRange(i, i + marker.size).contentEquals(marker)) {
                duplicate[i + 10] = '1'.code.toByte()
            }
        }
        val damaged = archive(manifestEntry)
        val central = damaged.size - 22 - 46 - manifestEntry.length
        damaged[central + 16] = damaged[central + 16].inc()
        for (bytes in listOf(duplicate, damaged)) {
            assertThrows(IOException::class.java) {
                runBlocking { unpackBackup(bytes.inputStream(), temp.newFolder()) }
            }
        }
    }
}
