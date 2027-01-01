package io.hibihako.app.data.storage

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import io.hibihako.app.data.preferences.AppPreferences
import io.hibihako.app.rendering.font.AppTypeface
import io.hibihako.app.rendering.font.FallbackFont
import java.io.File
import java.io.IOException
import java.io.Serializable
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.LinkOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal const val maxFontBytes = 64L * 1024 * 1024

internal data class FontFile(val id: String, val name: String) : Serializable

internal data class FontSelection(
    val primary: FontFile? = null,
    val fallback: FontFile? = null,
    val bold: Boolean = false,
) : Serializable {
    val files get() = listOfNotNull(primary, fallback)
}

internal data class AppFonts(val selection: FontSelection, private val base: AppTypeface?) {
    // Always start from both original faces, including when the preview toggles bold repeatedly.
    val typeface = when {
        !selection.bold -> base
        base == null -> AppTypeface(Typeface.DEFAULT_BOLD)
        else -> base.bold()
    }
}

internal class AppFontStore(
    context: Context,
    private val preferences: AppPreferences,
    private val dataMutex: Mutex,
) {
    private val resolver = context.contentResolver
    private val drafts = File(context.cacheDir, AppCache.fonts)
    private val saved = File(context.filesDir, "fonts")
    val presets = preferences.fontPresets

    suspend fun importFont(uri: Uri): FontFile = withContext(Dispatchers.IO) {
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: throw IOException("Missing font name")
        val extension = name.substringAfterLast('.', "").lowercase()
        require(extension == "ttf" || extension == "otf")
        val file = AppCache.createDraft {
            drafts.mkdirs()
            File.createTempFile("font", ".$extension", drafts)
        }
        try {
            val input = resolver.openInputStream(uri) ?: throw IOException("Cannot open font")
            input.use {
                file.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > maxFontBytes) throw IOException("Font too large")
                        output.write(buffer, 0, count)
                    }
                }
            }
            requireNotNull(Typeface.Builder(file).build())
            FontFile(file.name, name)
        } catch (error: Exception) {
            file.delete()
            AppCache.release(file)
            throw error
        }
    }

    suspend fun load(selection: FontSelection): AppFonts = withContext(Dispatchers.IO) {
        val files = selection.files.map { ref ->
            File(saved, ref.id).takeIf { it.isFile } ?: File(drafts, ref.id)
        }
        fun loadFace(file: File) = requireNotNull(Typeface.Builder(file).build())
        if (files.isEmpty()) return@withContext AppFonts(selection, null)
        val primary = loadFace(files.first())
        val fallback = if (files.size == 2 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val glyphs = files.first().inputStream().channel.use { channel ->
                primaryGlyphs(channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size()))
            }
            FallbackFont(loadFace(files[1]), glyphs)
        } else null
        AppFonts(selection, AppTypeface(primary, fallback))
    }

    private suspend fun update(block: suspend () -> Unit) = withContext(NonCancellable + Dispatchers.IO) {
        dataMutex.withLock { block() }
    }

    // A preset can be saved before applying the preview. Reuse its files on subsequent saves.
    private fun persist(selection: FontSelection) {
        saved.mkdirs()
        for (ref in selection.files) {
            val target = File(saved, ref.id)
            val draft = File(drafts, ref.id)
            if (!target.isFile && !draft.renameTo(target)) throw IOException("Cannot save font")
            AppCache.release(draft)
        }
    }

    suspend fun save(selection: FontSelection) = update {
        persist(selection)
        preferences.setFonts(selection)
        removeUnused()
    }

    suspend fun savePreset(name: String, selection: FontSelection) = update {
        persist(selection)
        preferences.addFontPreset(name, selection)
    }

    suspend fun renamePreset(id: String, name: String) = update {
        preferences.renameFontPreset(id, name)
    }

    suspend fun deletePreset(id: String, preview: FontSelection) = update {
        preferences.deleteFontPreset(id)
        removeUnused(preview)
    }

    suspend fun cleanAtStartup() = update { removeUnused() }

    // Backup and restore already hold dataMutex.
    fun backupFile(font: FontFile): File {
        require(fontFileName.matches(font.id))
        val file = File(saved, font.id)
        check(!Files.isSymbolicLink(saved.toPath()) && Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS))
        return file
    }

    fun importBackupFile(font: FontFile, source: File): String {
        require(fontFileName.matches(font.id))
        check(!Files.isSymbolicLink(saved.toPath()))
        saved.mkdirs()
        val file = File.createTempFile("font", ".${font.id.substringAfterLast('.')}", saved)
        try {
            source.inputStream().use { input -> file.outputStream().use { input.copyTo(it) } }
            return file.name
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    suspend fun removeUnused(preview: FontSelection = FontSelection()) {
        try {
            saved.removeUnusedFonts(preview, preferences.savedFonts())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("Hibihako", "Could not clean unused fonts", error)
        }
    }

    suspend fun discard(previous: FontSelection, keep: FontSelection = FontSelection()) = update {
        val discarded = previous.files - keep.files.toSet()
        if (discarded.isEmpty()) return@update
        for (ref in discarded) {
            val file = File(drafts, ref.id)
            file.delete()
            AppCache.release(file)
        }
        // A preview may have been the last reference after its preset was deleted.
        removeUnused(keep)
    }
}
