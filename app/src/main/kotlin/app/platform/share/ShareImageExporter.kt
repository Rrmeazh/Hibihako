package io.hibihako.app.platform.share

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import io.hibihako.app.data.storage.AppCache
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object ShareImageExporter {
    fun fileName(): String = "Hibihako-${UUID.randomUUID().toString().take(8)}.png"

    suspend fun shareIntent(context: Context, image: Bitmap): Intent = withContext(Dispatchers.IO) {
        AppCache.withCacheFiles { writeShare(context, image) }
    }

    private fun writeShare(context: Context, image: Bitmap): Intent {
        val directory = File(context.cacheDir, AppCache.shares)
        check(directory.isDirectory || directory.mkdirs()) { "Could not create share directory" }
        val expiration = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        directory.listFiles()?.filter { it.lastModified() < expiration }?.forEach { it.delete() }

        val file = File(directory, fileName())
        var written = false
        try {
            file.outputStream().use { writePng(image, it) }
            written = true
        } finally {
            if (!written) file.delete()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    suspend fun saveToGallery(context: Context, image: Bitmap) = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName())
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Hibihako")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
            ?: throw IOException("Could not create image")
        var published = false
        try {
            val stream = resolver.openOutputStream(uri) ?: throw IOException("Could not write image")
            stream.use { writePng(image, it) }
            val visible = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            if (resolver.update(uri, visible, null, null) != 1) throw IOException("Could not publish image")
            published = true
        } finally {
            if (!published) resolver.delete(uri, null, null)
        }
    }

    suspend fun saveToDocument(context: Context, uri: Uri, image: Bitmap) = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Could not write image")
        stream.use { writePng(image, it) }
    }

    private fun writePng(image: Bitmap, stream: OutputStream) {
        if (!image.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
            throw IOException("Could not encode share image")
        }
    }
}
