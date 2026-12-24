package io.hibihako.app.data

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.annotation.RequiresApi
import java.io.File
import java.io.IOException
import java.io.Serializable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class FontFile(val id: String, val name: String) : Serializable

internal data class FontSelection(
    val primary: FontFile? = null,
    val fallback: FontFile? = null,
) : Serializable {
    val files get() = listOfNotNull(primary, fallback)
}

internal data class AppFonts(val selection: FontSelection, val typeface: Typeface?)

internal class AppFontStore(context: Context) {
    private val resolver = context.contentResolver
    private val drafts = File(context.cacheDir, "fonts")
    private val saved = File(context.filesDir, "fonts")

    suspend fun importFont(uri: Uri): FontFile = withContext(Dispatchers.IO) {
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: throw IOException("Missing font name")
        val extension = name.substringAfterLast('.', "").lowercase()
        require(extension == "ttf" || extension == "otf")
        drafts.mkdirs()
        val file = File.createTempFile("font", ".$extension", drafts)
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
                        if (total > 64 * 1024 * 1024) throw IOException("Font too large")
                        output.write(buffer, 0, count)
                    }
                }
            }
            requireNotNull(Typeface.Builder(file).build())
            FontFile(file.name, name)
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    suspend fun load(selection: FontSelection): AppFonts = withContext(Dispatchers.IO) {
        val files = selection.files.map { ref ->
            File(saved, ref.id).takeIf { it.isFile } ?: File(drafts, ref.id)
        }
        val face = when {
            files.isEmpty() -> null
            files.size == 1 || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ->
                requireNotNull(Typeface.Builder(files.first()).build())
            else -> combinedTypeface(files[0], files[1])
        }
        AppFonts(selection, face)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun combinedTypeface(primary: File, fallback: File): Typeface {
        fun family(file: File) = FontFamily.Builder(Font.Builder(file).build()).build()
        return Typeface.CustomFallbackBuilder(family(primary))
            .addCustomFallback(family(fallback))
            .setSystemFallback("sans-serif")
            .build()
    }

    // Until Save, selected files are only previews and may be discarded.
    suspend fun save(selection: FontSelection, preferences: AppPreferences) = withContext(Dispatchers.IO) {
        saved.mkdirs()
        for (ref in selection.files) {
            val target = File(saved, ref.id)
            if (!target.isFile && !File(drafts, ref.id).renameTo(target)) throw IOException("Cannot save font")
        }
        preferences.setFonts(selection)
        val active = selection.files.map { it.id }
        saved.listFiles()?.forEach { if (it.name !in active) it.delete() }
    }

    fun discard(ref: FontFile) {
        File(drafts, ref.id).delete()
    }
}
