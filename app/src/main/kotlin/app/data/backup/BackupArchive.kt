package io.hibihako.app.data.backup

import android.util.JsonWriter
import io.hibihako.app.data.storage.maxFontBytes
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.CheckedInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal enum class BackupSection(val key: String) {
    Events("events"), Settings("settings"), Icon("icon"), Fonts("fonts"),
}

internal data class BackupSummary(
    val sections: Set<BackupSection>,
    val events: Int = 0,
    val tags: Int = 0,
    val customIcon: Boolean = false,
    val fontFiles: Int = 0,
    val presets: Int? = 0,
)

internal const val manifestEntry = "manifest.json"
internal const val eventsEntry = "anniversaries.json"
internal const val settingsEntry = "settings.json"
internal const val fontsEntry = "fonts.json"
internal const val iconEntry = "app-icon.png"

private const val mib = 1024L * 1024
private val backgroundEntry = Regex("""backgrounds/[1-9]\d*\.(png|jpg)""")
private val fontEntry = Regex("""fonts/font-?\d+\.(ttf|otf)""")

private fun limit(name: String) = when {
    name == manifestEntry -> mib
    name == settingsEntry || name == iconEntry -> 4 * mib
    name == fontsEntry -> 16 * mib
    name == eventsEntry -> 64 * mib
    fontEntry.matches(name) -> maxFontBytes
    backgroundEntry.matches(name) -> 128 * mib
    else -> throw InvalidBackupException()
}

private suspend fun InputStream.copyChecked(output: OutputStream, max: Long): Long {
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        currentCoroutineContext().ensureActive()
        val size = read(buffer)
        if (size < 0) return total
        total += size
        if (total > max) throw InvalidBackupException()
        output.write(buffer, 0, size)
    }
}

// A null output measures the same entries without reading every background and font.
internal class BackupArchive(private val output: ZipOutputStream?) {
    var uncompressedBytes = 0L
        private set

    suspend fun entry(name: String, size: Long, open: () -> InputStream) {
        if (size !in 1..limit(name)) throw InvalidBackupException()
        uncompressedBytes += size
        if (output == null) return
        output.putNextEntry(ZipEntry(name))
        open().use { check(it.copyChecked(output, size) == size) }
        output.closeEntry()
    }

    // Stream large event lists into the open entry. Closing the JSON writer must leave the ZIP open.
    suspend fun json(name: String, write: suspend (JsonWriter) -> Unit) {
        val max = limit(name)
        output?.putNextEntry(ZipEntry(name))
        val stream = object : OutputStream() {
            var count = 0L

            override fun write(value: Int) = write(byteArrayOf(value.toByte()), 0, 1)

            override fun write(bytes: ByteArray, offset: Int, length: Int) {
                count += length
                if (count > max) throw IOException("Backup metadata too large")
                output?.write(bytes, offset, length)
            }
        }
        JsonWriter(stream.bufferedWriter()).use { writer ->
            writer.beginObject()
            write(writer)
            writer.endObject()
        }
        uncompressedBytes += stream.count
        output?.closeEntry()
    }
}

// Use the central directory to detect truncated archives. Never use an entry path as a destination.
internal suspend fun unpackBackup(input: InputStream, directory: File): Map<String, File> {
    val archive = File(directory, "backup.zip")
    archive.outputStream().buffered().use { input.copyChecked(it, directory.usableSpace) }
    val files = mutableMapOf<String, File>()
    ZipFile(archive).use { zip ->
        var remaining = directory.usableSpace
        for (entry in zip.entries()) {
            val name = entry.name
            if (name in files || entry.size !in 1..minOf(limit(name), remaining)) throw InvalidBackupException()
            remaining -= entry.size
            val file = File.createTempFile("item-", null, directory)
            val crc = CRC32()
            val size = CheckedInputStream(zip.getInputStream(entry), crc).use { source ->
                file.outputStream().buffered().use { source.copyChecked(it, entry.size) }
            }
            if (size != entry.size || crc.value != entry.crc) throw InvalidBackupException()
            files[name] = file
        }
    }
    archive.delete()
    return files
}
