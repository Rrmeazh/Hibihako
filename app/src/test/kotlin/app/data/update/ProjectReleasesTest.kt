package io.hibihako.app.data.update

import io.hibihako.app.data.update.UpdateResult.Available
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ProjectReleasesTest {
    private val enabled = UpdateSettings(enabled = true, ignoredVersion = null)

    @Test
    fun manualCheckOnlyOffersDownloadsForNewerVersions() = runBlocking {
        assertEquals(Available("v0.6.1"), checkRelease("0.6.0") { Available("v0.6.1") })
        assertEquals(UpdateResult.UpToDate, checkRelease("0.6.0") { Available("v0.6.0") })
        assertEquals(UpdateResult.UpToDate, checkRelease("0.6.0") { Available("v0.5.0") })
    }

    @Test
    fun manualCheckDistinguishesMissingInvalidAndFailedResponses() = runBlocking {
        assertEquals(UpdateResult.NoPublicRelease, checkRelease("0.6.0") { null })
        assertEquals(UpdateResult.UnknownVersion, checkRelease("0.6.0") { Available("preview") })
        assertEquals(UpdateResult.Failed, checkRelease("0.6.0") { throw IOException("offline") })
    }

    @Test
    fun disabledCheckSkipsNetwork() = runBlocking {
        val result = startupUpdate(enabled.copy(enabled = false), "0.5.0") {
            throw AssertionError("Unexpected update request")
        }
        assertNull(result)
    }

    @Test
    fun onlyNewerStableVersionsPrompt() = runBlocking {
        for (tag in listOf(null, "invalid", "v0.6.0-beta", "v0.4.9", "v0.5.0")) {
            assertNull(startupUpdate(enabled, "0.5.0") { tag?.let { Available(it) } })
        }
        assertEquals(Available("v0.10.0"), startupUpdate(enabled, "0.5.0") { Available("v0.10.0") })
    }

    @Test
    fun ignoringOneVersionStillAllowsTheNext() = runBlocking {
        val settings = enabled.copy(ignoredVersion = "v0.5.1")
        assertNull(startupUpdate(settings, "0.5.0") { Available("0.5.1") })
        assertEquals(Available("v0.5.2"), startupUpdate(settings, "0.5.0") { Available("v0.5.2") })
    }

    @Test
    fun apkIsPinnedToTheOfferedReleaseAndItsDigest() = runBlocking {
        val hash = "ab".repeat(32)
        val release = parseRelease(JSONObject("""{"tag_name":"v1.2.3","assets":[
            {"name":"other.apk"},{"name":"Hibihako.apk","id":1234,"digest":"sha256:$hash"}]}"""))
        assertEquals(Available("v1.2.3", 1234, hash), startupUpdate(enabled, "1.2.2") { release })
        assertEquals("https://api.github.com/repos/Rrmeazh/Hibihako/releases/assets/1234", release.assetUrl)
        assertEquals("https://github.com/Rrmeazh/Hibihako/releases/download/v1.2.3/Hibihako.apk", release.apkUrl)
        assertEquals(Available("v1.2.3"), releaseFromRedirect(release.pageUrl))
        assertEquals(UpdateResult.UnknownVersion, checkRelease("1.2.2") { releaseFromRedirect(release.pageUrl + "/x") })
    }

    @Test
    fun rejectsUnexpectedReleaseData() {
        assertThrows(IllegalArgumentException::class.java) { releaseFromRedirect("https://example.com/v1.2.3") }
        assertThrows(IllegalArgumentException::class.java) {
            parseRelease(JSONObject("""{"tag_name":"v1.2.3","assets":[]}"""))
        }
        assertThrows(IllegalArgumentException::class.java) {
            parseRelease(JSONObject("""{"tag_name":"v1.2.3","assets":[{"name":"Hibihako.apk","digest":"bad"}]}"""))
        }
    }

    @Test
    fun failedRequestsAreSilent() = runBlocking {
        assertNull(startupUpdate(enabled, "0.5.0") { throw IOException("offline") })
    }

    @Test(expected = CancellationException::class)
    fun cancellationPropagates() = runBlocking<Unit> {
        startupUpdate(enabled, "0.5.0") { throw CancellationException() }
    }
}
