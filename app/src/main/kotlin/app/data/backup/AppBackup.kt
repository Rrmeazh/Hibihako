package io.hibihako.app.data.backup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.util.MalformedJsonException
import io.hibihako.app.data.database.AnniversaryRepository
import io.hibihako.app.data.database.AnniversarySnapshot
import io.hibihako.app.data.preferences.AppPreferences
import io.hibihako.app.data.preferences.SavedFonts
import io.hibihako.app.data.preferences.SavedSettings
import io.hibihako.app.data.storage.AppCache
import io.hibihako.app.data.storage.AppFontStore
import io.hibihako.app.data.storage.AppIconStore
import io.hibihako.app.data.storage.BackgroundPhotoStore
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.nio.charset.CharacterCodingException
import java.nio.file.Files
import java.time.DateTimeException
import java.util.zip.ZipException
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal class PreparedBackup(
    private val directory: File,
    val summary: BackupSummary,
    val events: PreparedEvents? = null,
    val settings: SavedSettings? = null,
    val icon: Bitmap? = null,
    val fonts: SavedFonts? = null,
    val files: Map<String, File> = emptyMap(),
) {
    fun discard() {
        directory.deleteRecursively()
        AppCache.release(directory)
    }
}

internal class AppBackup(
    private val context: Context,
    private val repository: AnniversaryRepository,
    private val photos: BackgroundPhotoStore,
    private val preferences: AppPreferences,
    private val icons: AppIconStore,
    private val fonts: AppFontStore,
) {
    private val events = AnniversaryBackup(context, photos)

    suspend fun estimate(sections: Set<BackupSection>) = withContext(Dispatchers.IO) {
        val archive = BackupArchive(null)
        write(archive, sections)
        archive.uncompressedBytes
    }

    suspend fun export(uri: Uri, sections: Set<BackupSection>): Unit = withContext(Dispatchers.IO) {
        val output = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Could not open backup destination")
        ZipOutputStream(output.buffered()).use { write(BackupArchive(it), sections) }
    }

    private suspend fun write(archive: BackupArchive, sections: Set<BackupSection>) {
        require(sections.isNotEmpty())
        val records = if (BackupSection.Events in sections) repository.snapshot() else null
        val library = if (BackupSection.Fonts in sections) preferences.fontLibrary() else null
        val icon = if (BackupSection.Icon in sections) icons.encoded() else null
        BackupManifest(sections, icon != null).writeTo(archive)
        if (records != null) events.write(archive, records)
        if (BackupSection.Settings in sections) preferences.settingsSnapshot().writeTo(archive)
        if (icon != null) archive.entry(iconEntry, icon.size.toLong()) { icon.inputStream() }
        if (library != null) {
            library.writeTo(archive)
            library.files.forEach { ref ->
                val file = fonts.backupFile(ref)
                archive.entry("fonts/${ref.id}", file.length(), file::inputStream)
            }
        }
    }

    suspend fun prepareRestore(uri: Uri): PreparedBackup {
        var directory: File? = null
        try {
            return withContext(Dispatchers.IO) {
                val staging = AppCache.createDraft {
                    Files.createTempDirectory(context.cacheDir.toPath(), AppCache.restorePrefix).toFile()
                }
                directory = staging
                val source = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open backup")
                source.buffered().use { input ->
                    input.mark(2)
                    val zip = input.read() == 'P'.code && input.read() == 'K'.code
                    input.reset()
                    if (zip) {
                        readArchive(staging, unpackBackup(input, staging).toMutableMap())
                    } else {
                        val legacy = input.readJson { events.read(it, staging) }
                        val summary = BackupSummary(setOf(BackupSection.Events), legacy.anniversaries.size, legacy.tags.size)
                        PreparedBackup(staging, summary, legacy)
                    }
                }
            }
        } catch (error: Throwable) {
            withContext(NonCancellable + Dispatchers.IO) {
                directory?.let {
                    it.deleteRecursively()
                    AppCache.release(it)
                }
            }
            throw when (error) {
                is CancellationException -> error
                is EOFException, is CharacterCodingException, is MalformedJsonException, is IllegalStateException,
                is IllegalArgumentException, is DateTimeException, is ZipException -> InvalidBackupException(error as Exception)
                else -> error
            }
        }
    }

    private suspend fun readArchive(directory: File, files: MutableMap<String, File>): PreparedBackup {
        fun take(name: String) = files.remove(name) ?: throw InvalidBackupException()
        val manifest = take(manifestEntry).inputStream().readJson(::readManifest)
        val sections = manifest.sections
        val records = if (BackupSection.Events in sections) {
            take(eventsEntry).inputStream().readJson { events.read(it, directory, files) }
        } else null
        val settings = if (BackupSection.Settings in sections) {
            take(settingsEntry).inputStream().readJson(::readSettings)
        } else null
        val icon = if (manifest.customIcon) readIcon(take(iconEntry)) else null
        val library = if (BackupSection.Fonts in sections) {
            take(fontsEntry).inputStream().readJson(::readFonts)
        } else null
        val stagedFonts = library?.files.orEmpty().associate { font ->
            currentCoroutineContext().ensureActive()
            val file = take("fonts/${font.id}")
            if (Typeface.Builder(file).build() == null) throw InvalidBackupException()
            font.id to file
        }
        if (files.isNotEmpty()) throw InvalidBackupException()
        val summary = BackupSummary(
            sections, records?.anniversaries.orEmpty().size, records?.tags.orEmpty().size,
            icon != null, stagedFonts.size, library?.presets.orEmpty().size,
        )
        return PreparedBackup(directory, summary, records, settings, icon, library, stagedFonts)
    }

    private fun readIcon(file: File): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outMimeType != "image/png" || bounds.outWidth !in 1..1024 || bounds.outWidth != bounds.outHeight) {
            throw InvalidBackupException()
        }
        return BitmapFactory.decodeFile(file.path) ?: throw InvalidBackupException()
    }

    // All changes run under dataMutex. Stage fresh files first and commit Room last, so
    // a failed transaction can still restore the old preferences, icon and file references.
    suspend fun restore(backup: PreparedBackup, sections: Set<BackupSection>) = withContext(Dispatchers.IO + NonCancellable) {
        require(sections.isNotEmpty() && backup.summary.sections.containsAll(sections))
        val records = backup.events.takeIf { BackupSection.Events in sections }
        val settings = backup.settings.takeIf { BackupSection.Settings in sections }
        val library = backup.fonts.takeIf { BackupSection.Fonts in sections }
        val replaceIcon = BackupSection.Icon in sections
        val oldIcon = if (replaceIcon) icons.snapshot() else null
        val oldSettings = settings?.let { preferences.settingsSnapshot() }
        val oldFonts = library?.let { preferences.fontLibrary() }
        val importedPhotos = mutableListOf<ByteArray>()
        var changedPreferences = false
        var changedIcon = false
        val previousPhotos = try {
            val snapshot = records?.let {
                AnniversarySnapshot(it.tags, it.anniversaries.map { item ->
                    val ref = item.photo?.let { file -> photos.importEncoded(file).also(importedPhotos::add) }
                    item.record.copy(backgroundPhoto = ref)
                })
            }
            val newFonts = library?.remap(library.files.associate { ref ->
                ref.id to fonts.importBackupFile(ref, backup.files.getValue(ref.id))
            })
            if (replaceIcon) {
                icons.save(backup.icon)
                changedIcon = true
            }
            if (settings != null || newFonts != null) {
                preferences.restore(settings, newFonts)
                changedPreferences = true
            }
            snapshot?.let { repository.replaceAll(it) }.orEmpty()
        } catch (error: Exception) {
            if (changedPreferences) runCatching { preferences.restore(oldSettings, oldFonts) }.onFailure(error::addSuppressed)
            if (changedIcon) runCatching { icons.save(oldIcon) }.onFailure(error::addSuppressed)
            importedPhotos.forEach { photos.remove(it) }
            throw error
        } finally {
            if (library != null) fonts.removeUnused()
        }
        previousPhotos.forEach { photos.remove(it) }
    }
}
