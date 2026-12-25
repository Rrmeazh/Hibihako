package io.hibihako.app.data

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProjectReleasesTest {
    private val enabled = UpdateSettings(enabled = true, ignoredVersion = null)

    @Test
    fun manualCheckOnlyOffersDownloadsForNewerVersions() = runBlocking {
        assertEquals(UpdateResult.Available("v0.6.1"), checkRelease("0.6.0") { "v0.6.1" })
        assertEquals(UpdateResult.UpToDate, checkRelease("0.6.0") { "v0.6.0" })
        assertEquals(UpdateResult.UpToDate, checkRelease("0.6.0") { "v0.5.0" })
    }

    @Test
    fun manualCheckDistinguishesMissingInvalidAndFailedResponses() = runBlocking {
        assertEquals(UpdateResult.NoPublicRelease, checkRelease("0.6.0") { null })
        assertEquals(UpdateResult.UnknownVersion, checkRelease("0.6.0") { "preview" })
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
            assertNull(startupUpdate(enabled, "0.5.0") { tag })
        }
        assertEquals("v0.10.0", startupUpdate(enabled, "0.5.0") { "v0.10.0" })
    }

    @Test
    fun ignoringOneVersionStillAllowsTheNext() = runBlocking {
        val settings = enabled.copy(ignoredVersion = "v0.5.1")
        assertNull(startupUpdate(settings, "0.5.0") { "0.5.1" })
        assertEquals("v0.5.2", startupUpdate(settings, "0.5.0") { "v0.5.2" })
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
