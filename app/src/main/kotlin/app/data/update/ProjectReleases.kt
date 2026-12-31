package io.hibihako.app.data.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val repository = "Rrmeazh/Hibihako"
internal const val hibihakoProjectUrl = "https://github.com/$repository"
private const val latestReleaseUrl = "$hibihakoProjectUrl/releases/latest"
private const val releasesApi = "https://api.github.com/repos/$repository/releases"
private const val apkName = "Hibihako.apk"

internal data class UpdateSettings(val enabled: Boolean, val ignoredVersion: String?)

internal sealed interface UpdateResult {
    data class Available(val tag: String, val assetId: Long? = null, val sha256: String? = null) : UpdateResult {
        val pageUrl get() = "$hibihakoProjectUrl/releases/tag/$tag"
        val assetUrl get() = assetId?.let { "$releasesApi/assets/$it" }
        val apkUrl get() = "$hibihakoProjectUrl/releases/download/$tag/$apkName"
    }
    data object UpToDate : UpdateResult
    data object NoPublicRelease : UpdateResult
    data object UnknownVersion : UpdateResult
    data object Failed : UpdateResult
}

internal suspend fun checkRelease(
    installedVersion: String,
    fetchRelease: suspend () -> UpdateResult.Available? = ::latestRelease,
): UpdateResult {
    val release = try {
        fetchRelease()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        return UpdateResult.Failed
    } ?: return UpdateResult.NoPublicRelease
    val comparison = compareReleaseVersions(release.tag, installedVersion) ?: return UpdateResult.UnknownVersion
    return if (comparison > 0) release else UpdateResult.UpToDate
}

internal suspend fun startupUpdate(
    settings: UpdateSettings,
    installedVersion: String,
    fetchRelease: suspend () -> UpdateResult.Available? = ::latestRelease,
): UpdateResult.Available? {
    if (!settings.enabled) return null
    val result = checkRelease(installedVersion, fetchRelease) as? UpdateResult.Available ?: return null
    if (settings.ignoredVersion?.let { compareReleaseVersions(result.tag, it) } == 0) return null
    return result
}

internal inline fun <T> githubRequest(url: String, block: (HttpURLConnection) -> T): T {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        useCaches = false
        connectTimeout = 8_000
        readTimeout = 15_000
        setRequestProperty("User-Agent", "Hibihako")
    }
    return try {
        block(connection)
    } finally {
        connection.disconnect()
    }
}

private suspend fun latestRelease(): UpdateResult.Available? = withContext(Dispatchers.IO) {
    try {
        githubRequest("$releasesApi/latest") { api ->
            api.setRequestProperty("Accept", "application/vnd.github+json")
            when (val status = api.responseCode) {
                200 -> api.inputStream.bufferedReader().use { parseRelease(JSONObject(it.readText())) }
                404 -> null
                else -> throw IOException("GitHub release request returned HTTP $status")
            }
        }
    } catch (_: IOException) {
        // GitHub's public page redirects to the latest tag even when the API is rate-limited.
        ensureActive()
        githubRequest(latestReleaseUrl) { page ->
            when (val status = page.responseCode) {
                301, 302, 303, 307, 308 -> releaseFromRedirect(page.getHeaderField("Location").orEmpty())
                200, 404 -> null
                else -> throw IOException("GitHub release page returned HTTP $status")
            }
        }
    }
}

internal fun releaseFromRedirect(location: String): UpdateResult.Available {
    val prefix = "$hibihakoProjectUrl/releases/tag/"
    require(location.startsWith(prefix))
    return UpdateResult.Available(location.removePrefix(prefix))
}

internal fun parseRelease(json: JSONObject): UpdateResult.Available {
    val tag = json.getString("tag_name").trim()
    require(tag.isNotEmpty())
    val assets = json.getJSONArray("assets")
    for (index in 0 until assets.length()) {
        val asset = assets.getJSONObject(index)
        if (asset.optString("name") != apkName) continue
        val digest = if (asset.isNull("digest")) null else asset.getString("digest")
        if (digest != null) require(digest.matches(Regex("sha256:[0-9a-fA-F]{64}")))
        return UpdateResult.Available(tag, asset.getLong("id"), digest?.substringAfter(':'))
    }
    throw IllegalArgumentException("Missing release APK")
}

private val releaseVersion = Regex("""[vV]?([0-9]+)\.([0-9]+)\.([0-9]+)(?:\+[0-9A-Za-z.-]+)?""")

private fun versionParts(value: String): List<Int>? {
    val parts = releaseVersion.matchEntire(value.trim())?.groupValues ?: return null
    return parts.drop(1).map { it.toIntOrNull() ?: return null }
}

private fun compareReleaseVersions(latest: String, installed: String): Int? {
    val remoteVersion = versionParts(latest) ?: return null
    val localVersion = versionParts(installed) ?: return null
    for (index in remoteVersion.indices) {
        val comparison = remoteVersion[index].compareTo(localVersion[index])
        if (comparison != 0) return comparison
    }
    return 0
}
