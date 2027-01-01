package io.hibihako.app.platform.camera

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import io.hibihako.app.data.storage.AppCache
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Keep the previous original until the replacement has actually been cropped.
internal class CameraCapture(
    private val context: Context,
    private val state: SavedStateHandle,
    private val scope: CoroutineScope,
) {
    private val directory = File(context.cacheDir, AppCache.camera)
    private val pending = "camera.pending"
    private val selected = "camera.selected"

    init {
        // The process may have been reclaimed while the camera was in front.
        // Protect both files before the ViewModel starts its cache scan.
        file(pending)?.let(AppCache::retain)
        file(selected)?.let(AppCache::retain)
    }

    private fun file(key: String): File? = (state.get<Any>(key) as? String)
        ?.takeIf { it.startsWith("photo-") && it.endsWith(".jpg") && '/' !in it }
        ?.let { File(directory, it) }

    private fun uri(file: File) = FileProvider.getUriForFile(context, "${context.packageName}.share", file)

    val pendingUri: Uri? get() = file(pending)?.let(::uri)

    suspend fun prepare(): Uri {
        var draft: File? = null
        try {
            val (name, output) = withContext(Dispatchers.IO) {
                val file = AppCache.createDraft {
                    directory.mkdirs()
                    File.createTempFile("photo-", ".jpg", directory)
                }
                draft = file
                file.name to uri(file)
            }
            state[pending] = name
            return output
        } catch (error: Exception) {
            draft?.let(::discard)
            throw error
        }
    }

    fun cancel() = remove(pending)

    fun accept() {
        remove(selected)
        // A gallery selection has no pending camera file.
        state[selected] = state.remove<String>(pending)
    }

    fun clear() {
        cancel()
        remove(selected)
    }

    private fun remove(key: String) {
        file(key)?.let(::discard)
        state.remove<String>(key)
    }

    private fun discard(file: File) {
        AppCache.release(file)
        scope.launch(Dispatchers.IO) { file.delete() }
    }
}
