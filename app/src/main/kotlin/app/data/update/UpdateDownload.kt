package io.hibihako.app.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import io.hibihako.app.data.storage.AppCache
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

internal sealed interface UpdateDownload {
    data class Progress(val percent: Int?) : UpdateDownload
    data class Ready(val apk: File) : UpdateDownload
    data class Failed(val release: UpdateResult.Available, val invalid: Boolean) : UpdateDownload
}

internal fun downloadUpdate(context: Context, release: UpdateResult.Available) = flow<UpdateDownload> {
    emit(UpdateDownload.Progress(null))
    val apk = AppCache.createDraft {
        val dir = File(context.cacheDir, AppCache.updates).apply { mkdirs() }
        File.createTempFile("Hibihako-", ".apk", dir)
    }
    try {
        downloadApk(release, apk) { emit(UpdateDownload.Progress(it)) }
        currentCoroutineContext().ensureActive()
        verifyUpdate(context, apk, release.tag)
        emit(UpdateDownload.Ready(apk))
        // Keep the package available while the user visits Settings or the system installer.
        awaitCancellation()
    } finally {
        apk.delete()
        AppCache.release(apk)
    }
}.flowOn(Dispatchers.IO).catch { error ->
    if (error !is Exception || error is CancellationException) throw error
    emit(UpdateDownload.Failed(release, error is InvalidUpdate))
}

internal class InvalidUpdate : IOException()

private val assetHosts = setOf(
    "github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com",
    "github-releases.githubusercontent.com",
)

internal fun githubAssetRedirect(location: String): String {
    val uri = URI(location)
    require(uri.scheme == "https" && uri.host in assetHosts && uri.userInfo == null && (uri.port == -1 || uri.port == 443))
    return location
}

private suspend fun downloadApk(release: UpdateResult.Available, target: File, progress: suspend (Int) -> Unit) {
    // The asset API can redirect straight to GitHub's storage even when github.com is unreachable.
    var url = release.assetUrl ?: release.apkUrl
    repeat(5) {
        currentCoroutineContext().ensureActive()
        githubRequest(url) { connection ->
            connection.setRequestProperty("Accept", "application/octet-stream")
            val status = try {
                connection.responseCode
            } catch (error: IOException) {
                if (url != release.assetUrl) throw error
                url = release.apkUrl
                return@githubRequest
            }
            when (status) {
                301, 302, 303, 307, 308 -> url = githubAssetRedirect(connection.getHeaderField("Location").orEmpty())
                200 -> {
                    connection.inputStream.use {
                        copyApk(it, target, connection.contentLengthLong, release.sha256, progress)
                    }
                    return
                }
                else -> {
                    if (url != release.assetUrl) throw IOException("GitHub download returned HTTP $status")
                    url = release.apkUrl
                }
            }
        }
    }
    throw IOException("Too many release redirects")
}

private const val maxApkBytes = 64L * 1024 * 1024

internal suspend fun copyApk(
    input: InputStream,
    target: File,
    length: Long,
    sha256: String?,
    progress: suspend (Int) -> Unit,
) {
    if (length > maxApkBytes) throw InvalidUpdate()
    val digest = sha256?.let { MessageDigest.getInstance("SHA-256") }
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    var percent = -1
    target.outputStream().use { output ->
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > maxApkBytes || (length >= 0 && total > length)) throw InvalidUpdate()
            output.write(buffer, 0, count)
            digest?.update(buffer, 0, count)
            if (length > 0) {
                val next = (100 * total / length).toInt()
                if (next != percent) progress(next)
                percent = next
            }
        }
    }
    if (total == 0L || (length >= 0 && total != length)) throw IOException("Incomplete APK")
    if (digest != null && !digest.digest().joinToString("") { "%02x".format(it) }.equals(sha256, ignoreCase = true)) {
        throw InvalidUpdate()
    }
}

@Suppress("DEPRECATION")
private fun verifyUpdate(context: Context, apk: File, tag: String) {
    val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
    val flags = if (modern) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    fun PackageInfo.signers() = if (modern) signingInfo?.apkContentsSigners?.toSet() else signatures?.toSet()

    val manager = context.packageManager
    val installed = manager.getPackageInfo(context.packageName, flags)
    val update = manager.getPackageArchiveInfo(apk.path, flags) ?: throw InvalidUpdate()
    val signers = installed.signers()
    if (update.packageName != installed.packageName || update.versionName != tag.trimStart('v', 'V') ||
        PackageInfoCompat.getLongVersionCode(update) <= PackageInfoCompat.getLongVersionCode(installed) ||
        signers.isNullOrEmpty() || update.signers() != signers
    ) throw InvalidUpdate()
}
