package io.hibihako.app.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val repository = "Rrmeazh/Hibihako"
internal const val hibihakoProjectUrl = "https://github.com/$repository"
internal const val latestReleaseUrl = "$hibihakoProjectUrl/releases/latest"
private const val latestReleaseApi = "https://api.github.com/repos/$repository/releases/latest"

internal data class UpdateSettings(val enabled: Boolean, val ignoredVersion: String?)

internal sealed interface UpdateResult {
    data class Available(val tag: String) : UpdateResult
    data object UpToDate : UpdateResult
    data object NoPublicRelease : UpdateResult
    data object UnknownVersion : UpdateResult
    data object Failed : UpdateResult
}

internal suspend fun checkRelease(
    installedVersion: String,
    fetchTag: suspend () -> String? = ::latestReleaseTag,
): UpdateResult {
    val tag = try {
        fetchTag()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        return UpdateResult.Failed
    } ?: return UpdateResult.NoPublicRelease
    val comparison = compareReleaseVersions(tag, installedVersion) ?: return UpdateResult.UnknownVersion
    return if (comparison > 0) UpdateResult.Available(tag) else UpdateResult.UpToDate
}

internal suspend fun startupUpdate(
    settings: UpdateSettings,
    installedVersion: String,
    fetchTag: suspend () -> String? = ::latestReleaseTag,
): String? {
    if (!settings.enabled) return null
    val result = checkRelease(installedVersion, fetchTag) as? UpdateResult.Available ?: return null
    if (settings.ignoredVersion?.let { compareReleaseVersions(result.tag, it) } == 0) return null
    return result.tag
}

private suspend fun latestReleaseTag(): String? = withContext(Dispatchers.IO) {
    val connection = (URL(latestReleaseApi).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Hibihako")
    }
    try {
        when (val status = connection.responseCode) {
            HttpURLConnection.HTTP_OK -> connection.inputStream.bufferedReader().use { reader ->
                JSONObject(reader.readText()).getString("tag_name").trim().takeIf { it.isNotEmpty() }
                    ?: throw IOException("Empty GitHub release tag")
            }
            HttpURLConnection.HTTP_NOT_FOUND -> null
            else -> throw IOException("GitHub release request returned HTTP $status")
        }
    } finally {
        connection.disconnect()
    }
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
