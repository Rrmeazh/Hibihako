package io.hibihako.app.data.backup

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import io.hibihako.app.data.database.AnniversaryEntity
import io.hibihako.app.data.database.AnniversarySnapshot
import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.database.TagEntity
import io.hibihako.app.data.reminder.ReminderSettings
import io.hibihako.app.data.storage.BackgroundPhoto
import io.hibihako.app.data.storage.BackgroundPhotoStore
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.Base64
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal const val backupFormat = "hibihako"
internal const val backupVersion = 2
private const val photoChunkSize = 48 * 1024

internal class InvalidBackupException(cause: Exception? = null) :
    IOException("Invalid or unsupported Hibihako backup", cause)

internal data class PendingAnniversary(val record: AnniversaryEntity, val photo: File?)

internal data class PreparedEvents(val tags: List<TagEntity>, val anniversaries: List<PendingAnniversary>)

internal class AnniversaryBackup(private val context: Context, private val photos: BackgroundPhotoStore) {
    suspend fun write(archive: BackupArchive, snapshot: AnniversarySnapshot) {
        val paths = mutableMapOf<Long, String>()
        for (record in snapshot.anniversaries) {
            val photo = record.backgroundPhoto ?: continue
            val extension = photos.openEncoded(photo).use { if (it.read() == 0x89) "png" else "jpg" }
            val name = "backgrounds/${record.id}.$extension"
            archive.entry(name, photos.encodedSize(photo)) { photos.openEncoded(photo) }
            paths[record.id] = name
        }
        archive.json(eventsEntry) { writer ->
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
                writer.name("backgroundPhoto").value(paths[record.id])
                writer.endObject()
            }
            writer.endArray()
        }
    }

    // Legacy JSON embeds Base64 chunks. ZIP records reference checked, staged files.
    suspend fun read(reader: JsonReader, directory: File, files: MutableMap<String, File>? = null): PreparedEvents {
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
                    if (version != 1L) throw InvalidBackupException()
                }
                "tags" -> tags = reader.readArray { readTag(reader) }
                "anniversaries" -> anniversaries = reader.readArray { readAnniversary(reader, directory, files) }
                else -> reader.skipValue()
            }
        }
        if (files == null && (format != backupFormat || version == null)) {
            throw InvalidBackupException()
        }
        val restoredTags = tags ?: throw InvalidBackupException()
        val restoredAnniversaries = anniversaries ?: throw InvalidBackupException()
        validateBackupLinks(restoredTags, restoredAnniversaries)
        return PreparedEvents(restoredTags, restoredAnniversaries)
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

    private suspend fun readAnniversary(
        reader: JsonReader,
        directory: File,
        files: MutableMap<String, File>?,
    ): PendingAnniversary {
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
                "backgroundPhoto" -> photo = reader.readOptional {
                    if (files == null) readPhoto(reader, directory) else {
                        val path = reader.readText()
                        if (!path.startsWith("backgrounds/")) throw InvalidBackupException()
                        files.remove(path) ?: throw InvalidBackupException()
                    }
                }
                else -> reader.skipValue()
            }
        }
        if (photo != null && color != null) throw InvalidBackupException()
        if (photo != null) {
            try {
                BackgroundPhoto.load(context, Uri.fromFile(photo)).bitmap.recycle()
            } catch (error: IOException) {
                throw InvalidBackupException(error)
            }
        }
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
