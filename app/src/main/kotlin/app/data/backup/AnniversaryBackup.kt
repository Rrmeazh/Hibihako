package io.hibihako.app.data.backup

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import android.util.MalformedJsonException
import io.hibihako.app.data.database.AnniversaryEntity
import io.hibihako.app.data.database.AnniversaryRepository
import io.hibihako.app.data.database.AnniversarySnapshot
import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.database.TagEntity
import io.hibihako.app.data.reminder.ReminderSettings
import io.hibihako.app.data.storage.AppCache
import io.hibihako.app.data.storage.BackgroundPhoto
import io.hibihako.app.data.storage.BackgroundPhotoStore
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.nio.charset.CharacterCodingException
import java.nio.file.Files
import java.time.DateTimeException
import java.time.LocalDate
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private const val backupFormat = "hibihako"
private const val backupVersion = 1
private const val photoChunkSize = 48 * 1024

internal class InvalidBackupException(cause: Exception? = null) :
    IOException("Invalid or unsupported Hibihako backup", cause)

internal data class PendingAnniversary(val record: AnniversaryEntity, val photo: File?)

internal class PreparedBackup(
    private val directory: File,
    val tags: List<TagEntity>,
    val anniversaries: List<PendingAnniversary>,
) {
    fun discard() {
        directory.deleteRecursively()
        AppCache.release(directory)
    }
}

internal class AnniversaryBackup(
    private val context: Context,
    private val repository: AnniversaryRepository,
    private val photos: BackgroundPhotoStore,
) {
    suspend fun export(uri: Uri): Unit = withContext(Dispatchers.IO) {
        val snapshot = repository.snapshot()
        val output = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Could not open backup destination")
        JsonWriter(output.bufferedWriter()).use { writer ->
            writer.setIndent("  ")
            writer.beginObject()
            writer.name("format").value(backupFormat)
            writer.name("version").value(backupVersion)
            writer.name("tags").beginArray()
            snapshot.tags.forEach { tag ->
                writer.beginObject()
                writer.name("id").value(tag.id)
                writer.name("name").value(tag.name)
                writer.endObject()
            }
            writer.endArray()
            writer.name("anniversaries").beginArray()
            snapshot.anniversaries.forEach { record ->
                currentCoroutineContext().ensureActive()
                writer.beginObject()
                writer.name("id").value(record.id)
                writer.name("name").value(record.name)
                writer.name("date").value(LocalDate.ofEpochDay(record.epochDay).toString())
                writer.name("tagId").value(record.tagId)
                if (record.note.isNotEmpty()) writer.name("note").value(record.note)
                writer.name("roundedCountdown").value(record.style.roundedCountdown)
                writer.name("showTag").value(record.style.showTag)
                writer.name("showBrand").value(record.style.showBrand)
                if (record.reminder != ReminderSettings()) {
                    with(record.reminder) {
                        writer.name("reminder").beginObject()
                        writer.name("enabled").value(enabled)
                        writer.name("yearly").value(yearly)
                        writer.name("milestones").value(milestones)
                        writer.name("customEnabled").value(customEnabled)
                        writer.name("customDays").beginArray()
                        customDays.forEach { writer.value(it) }
                        writer.endArray()
                        writer.name("minuteOfDay").value(minuteOfDay)
                        writer.endObject()
                    }
                }
                record.lastReminderDay?.let { writer.name("lastReminderDay").value(it) }
                writer.name("backgroundColor").value(record.backgroundColor)
                writer.name("backgroundPhoto")
                val photo = record.backgroundPhoto
                if (photo == null) writer.nullValue() else writePhoto(writer, photo)
                writer.endObject()
            }
            writer.endArray()
            writer.endObject()
        }
    }

    private suspend fun writePhoto(writer: JsonWriter, reference: ByteArray) {
        val encoder = Base64.getEncoder()
        val chunk = ByteArray(photoChunkSize)
        writer.beginArray()
        photos.openEncoded(reference).use { input ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val size = input.read(chunk)
                if (size < 0) break
                writer.value(encoder.encodeToString(if (size == chunk.size) chunk else chunk.copyOf(size)))
            }
        }
        writer.endArray()
    }

    suspend fun prepareRestore(uri: Uri): PreparedBackup {
        // Keep ownership of the staging directory even if cancellation happens during an IO handoff.
        var directory: File? = null
        try {
            return withContext(Dispatchers.IO) {
                val staging = AppCache.createDraft {
                    Files.createTempDirectory(context.cacheDir.toPath(), AppCache.restorePrefix).toFile()
                }
                directory = staging
                val source = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Could not open backup")
                val reader = InputStreamReader(source, Charsets.UTF_8.newDecoder()).buffered()
                JsonReader(reader).use { readBackup(it, staging) }
            }
        } catch (error: Throwable) {
            withContext(NonCancellable + Dispatchers.IO) {
                directory?.let {
                    it.deleteRecursively()
                    AppCache.release(it)
                }
            }
            throw when (error) {
                is EOFException, is CharacterCodingException, is MalformedJsonException, is IllegalStateException,
                is NumberFormatException, is DateTimeException -> InvalidBackupException(error as Exception)
                else -> error
            }
        }
    }

    suspend fun restore(backup: PreparedBackup) = withContext(NonCancellable) {
        val importedPhotos = mutableListOf<ByteArray>()
        val previousPhotos = try {
            val records = backup.anniversaries.map { item ->
                val reference = item.photo?.let { photos.importEncoded(it).also(importedPhotos::add) }
                item.record.copy(backgroundPhoto = reference)
            }
            repository.replaceAll(AnniversarySnapshot(backup.tags, records))
        } catch (error: Exception) {
            importedPhotos.forEach { photos.remove(it) }
            throw error
        }
        previousPhotos.forEach { photos.remove(it) }
    }

    private suspend fun readBackup(reader: JsonReader, directory: File): PreparedBackup {
        var format: String? = null
        var version: Long? = null
        var tags: List<TagEntity>? = null
        var anniversaries: List<PendingAnniversary>? = null
        reader.fields {
            when (it) {
                "format" -> {
                    format = reader.readText()
                    if (format != backupFormat) throw InvalidBackupException()
                }
                "version" -> {
                    version = reader.readInteger()
                    if (version != backupVersion.toLong()) throw InvalidBackupException()
                }
                "tags" -> tags = reader.readArray { readTag(reader) }
                "anniversaries" -> anniversaries = reader.readArray { readAnniversary(reader, directory) }
                else -> reader.skipValue()
            }
        }
        if (format != backupFormat || version == null || reader.peek() != JsonToken.END_DOCUMENT) {
            throw InvalidBackupException()
        }
        val restoredTags = tags ?: throw InvalidBackupException()
        val restoredAnniversaries = anniversaries ?: throw InvalidBackupException()
        validateBackupLinks(restoredTags, restoredAnniversaries)
        return PreparedBackup(directory, restoredTags, restoredAnniversaries)
    }

    private suspend fun readTag(reader: JsonReader): TagEntity {
        var id: Long? = null
        var name: String? = null
        reader.fields {
            when (it) {
                "id" -> id = reader.readId()
                "name" -> name = reader.readName()
                else -> reader.skipValue()
            }
        }
        return TagEntity(name ?: throw InvalidBackupException(), id ?: throw InvalidBackupException())
    }

    private suspend fun readAnniversary(reader: JsonReader, directory: File): PendingAnniversary {
        var id: Long? = null
        var name: String? = null
        var date: LocalDate? = null
        var tagId: Long? = null
        var note = ""
        var style = AnniversaryStyle()
        var reminder = ReminderSettings()
        var lastReminderDay: Long? = null
        var color: Int? = null
        var photo: File? = null
        reader.fields {
            when (it) {
                "id" -> id = reader.readId()
                "name" -> name = reader.readName()
                "date" -> date = LocalDate.parse(reader.readText())
                "tagId" -> tagId = reader.readOptional { reader.readId() }
                "note" -> note = reader.readText()
                "roundedCountdown" -> style = style.copy(roundedCountdown = reader.nextBoolean())
                "showTag" -> style = style.copy(showTag = reader.nextBoolean())
                "showBrand" -> style = style.copy(showBrand = reader.nextBoolean())
                "reminder" -> reminder = reader.readReminder()
                "lastReminderDay" -> lastReminderDay = LocalDate.ofEpochDay(reader.readInteger()).toEpochDay()
                "backgroundColor" -> color = reader.readOptional {
                    val value = reader.readInteger()
                    if (value !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) throw InvalidBackupException()
                    value.toInt()
                }
                "backgroundPhoto" -> photo = reader.readOptional { readPhoto(reader, directory) }
                else -> reader.skipValue()
            }
        }
        if (photo != null && color != null) throw InvalidBackupException()
        return PendingAnniversary(
            AnniversaryEntity(
                name = name ?: throw InvalidBackupException(),
                epochDay = date?.toEpochDay() ?: throw InvalidBackupException(),
                tagId = tagId,
                backgroundColor = color,
                note = note,
                style = style,
                reminder = reminder,
                lastReminderDay = lastReminderDay,
                id = id ?: throw InvalidBackupException(),
            ),
            photo,
        )
    }

    private suspend fun readPhoto(reader: JsonReader, directory: File): File {
        val photo = File.createTempFile("photo-", ".image", directory)
        val decoder = Base64.getDecoder()
        photo.outputStream().buffered().use { output ->
            reader.beginArray()
            while (reader.hasNext()) {
                currentCoroutineContext().ensureActive()
                val chunk = reader.readText()
                if (chunk.isEmpty() || chunk.length > photoChunkSize / 3 * 4) throw InvalidBackupException()
                val decoded = try {
                    decoder.decode(chunk)
                } catch (error: IllegalArgumentException) {
                    throw InvalidBackupException(error)
                }
                output.write(decoded)
            }
            reader.endArray()
        }
        try {
            BackgroundPhoto.load(context, Uri.fromFile(photo)).bitmap.recycle()
        } catch (error: IOException) {
            throw InvalidBackupException(error)
        }
        return photo
    }
}

internal fun validateBackupLinks(tags: List<TagEntity>, anniversaries: List<PendingAnniversary>) {
    val tagIds = HashSet<Long>()
    val tagNames = HashSet<String>()
    tags.forEach { tag ->
        // SQLite NOCASE folds ASCII letters only.
        val name = tag.name.map { if (it in 'A'..'Z') it.lowercaseChar() else it }.joinToString("")
        if (!tagIds.add(tag.id) || !tagNames.add(name)) throw InvalidBackupException()
    }
    val ids = HashSet<Long>()
    anniversaries.forEach { item ->
        val tagId = item.record.tagId
        if (!ids.add(item.record.id) || (tagId != null && tagId !in tagIds)) {
            throw InvalidBackupException()
        }
    }
}

private suspend fun JsonReader.readReminder(): ReminderSettings {
    var settings = ReminderSettings()
    fields { key ->
        when (key) {
            "enabled" -> settings = settings.copy(enabled = nextBoolean())
            "yearly" -> settings = settings.copy(yearly = nextBoolean())
            "milestones" -> settings = settings.copy(milestones = nextBoolean())
            "customEnabled" -> settings = settings.copy(customEnabled = nextBoolean())
            "customDays" -> settings = settings.copy(customDays = readArray { readInt() }.distinct().sorted())
            "minuteOfDay" -> settings = settings.copy(minuteOfDay = readInt())
            else -> skipValue()
        }
    }
    if (!settings.valid()) throw InvalidBackupException()
    return settings
}

private fun JsonReader.readInt(): Int {
    val value = readInteger()
    if (value !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) throw InvalidBackupException()
    return value.toInt()
}

private suspend inline fun JsonReader.fields(read: (String) -> Unit) {
    val fields = HashSet<String>()
    beginObject()
    while (hasNext()) {
        currentCoroutineContext().ensureActive()
        val name = nextName()
        if (!fields.add(name)) throw InvalidBackupException()
        read(name)
    }
    endObject()
}

private suspend inline fun <T> JsonReader.readArray(read: () -> T): List<T> = buildList {
    beginArray()
    while (hasNext()) {
        currentCoroutineContext().ensureActive()
        add(read())
    }
    endArray()
}

private inline fun <T> JsonReader.readOptional(read: () -> T): T? {
    if (peek() != JsonToken.NULL) return read()
    nextNull()
    return null
}

private fun JsonReader.readText(): String {
    if (peek() != JsonToken.STRING) throw InvalidBackupException()
    return nextString()
}

private fun JsonReader.readName(): String = readText().also {
    if (it.isBlank()) throw InvalidBackupException()
}

private fun JsonReader.readInteger(): Long {
    if (peek() != JsonToken.NUMBER) throw InvalidBackupException()
    return nextString().toLongOrNull() ?: throw InvalidBackupException()
}

private fun JsonReader.readId(): Long = readInteger().also {
    if (it !in 1 until Long.MAX_VALUE) throw InvalidBackupException()
}
