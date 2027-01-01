package io.hibihako.app.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

internal class AppIconStore(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "app-icon.png"))
    private val current = MutableStateFlow<Bitmap?>(null)
    val icon = current.asStateFlow()

    fun encoded(): ByteArray? = try {
        file.readFully()
    } catch (error: FileNotFoundException) {
        if (file.baseFile.exists()) throw error
        null
    }

    fun snapshot(): Bitmap? = encoded()?.let {
        BitmapFactory.decodeByteArray(it, 0, it.size) ?: throw IOException("Invalid saved icon")
    }

    suspend fun load() = withContext(Dispatchers.IO) {
        current.value = try {
            snapshot()
        } catch (error: IOException) {
            Log.w("Hibihako", "Could not read custom icon", error)
            null
        }
    }

    suspend fun save(bitmap: Bitmap?) = withContext(Dispatchers.IO + NonCancellable) {
        if (bitmap == null) {
            file.delete()
            if (file.baseFile.exists()) throw IOException("Could not reset icon")
        } else {
            val output = file.startWrite()
            try {
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) throw IOException("Could not encode icon")
                file.finishWrite(output)
            } catch (error: Exception) {
                file.failWrite(output)
                throw error
            }
        }
        current.value = bitmap
    }
}
