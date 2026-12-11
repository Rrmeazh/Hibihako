package io.hibihako.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class BackgroundPhotoStore(private val context: Context) {
    private val directory = File(context.filesDir, "background_photos")
    private val referenceFormat = Regex("photo:[0-9a-f-]{36}")

    suspend fun load(reference: ByteArray): BackgroundImage? {
        val file = resolve(reference)
        if (file != null) {
            val uri = Uri.fromFile(file)
            val loaded = BackgroundPhoto.load(context, uri)
            return BackgroundImage(loaded.bitmap, loaded.originalShortSide, uri)
        }
        // Earlier local records contain a small JPEG directly in Room.
        return withContext(Dispatchers.Default) {
            BitmapFactory.decodeByteArray(reference, 0, reference.size)?.let {
                BackgroundImage(it, minOf(it.width, it.height))
            }
        }
    }

    suspend fun write(bitmap: Bitmap): ByteArray = withContext(Dispatchers.IO) {
        val format = if (bitmap.hasAlpha()) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        save { file ->
            file.outputStream().use {
                if (!bitmap.compress(format, 95, it)) throw IOException("Could not save background photo")
            }
        }
    }

    fun openEncoded(reference: ByteArray): InputStream =
        resolve(reference)?.inputStream() ?: reference.inputStream()

    suspend fun importEncoded(source: File): ByteArray = withContext(Dispatchers.IO) {
        save { file -> source.copyTo(file) }
    }

    private fun save(writeFile: (File) -> Unit): ByteArray {
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("Could not create background photo directory")
        }
        val name = UUID.randomUUID().toString()
        val file = File(directory, name)
        var saved = false
        try {
            writeFile(file)
            saved = true
            return "photo:$name".encodeToByteArray()
        } finally {
            if (!saved) file.delete()
        }
    }

    suspend fun remove(reference: ByteArray?) = withContext(Dispatchers.IO) {
        reference?.let { resolve(it)?.delete() }
    }

    private fun resolve(reference: ByteArray): File? {
        if (reference.size != 42) return null
        val value = reference.decodeToString()
        return if (referenceFormat.matches(value)) File(directory, value.substringAfter(':')) else null
    }
}
