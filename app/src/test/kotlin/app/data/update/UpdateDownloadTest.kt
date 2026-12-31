package io.hibihako.app.data.update

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UpdateDownloadTest {
    @get:Rule val temp = TemporaryFolder()
    private val file by lazy { temp.newFile() }

    @Test
    fun onlyFollowsOfficialHttpsAssetRedirects() {
        val asset = "https://release-assets.githubusercontent.com/download?token=example"
        assertEquals(asset, githubAssetRedirect(asset))
        for (url in listOf("http://github.com/apk", "https://github.com.example.com/",
            "https://github.com@other.example/", "https://github.com:8080/", "/relative")) {
            assertThrows(IllegalArgumentException::class.java) { githubAssetRedirect(url) }
        }
    }

    @Test
    fun reportsProgressAndChecksSha256() = runBlocking {
        val progress = mutableListOf<Int>()
        val bytes = ByteArray(DEFAULT_BUFFER_SIZE * 2)
        copyApk(bytes.inputStream(), file, bytes.size.toLong(), null) { progress += it }
        assertEquals(listOf(50, 100), progress)
        assertArrayEquals(bytes, file.readBytes())
        val hash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        copyApk("abc".byteInputStream(), file, -1, hash) { error("Unknown length") }
        assertEquals("abc", file.readText())
    }

    @Test
    fun rejectsBadDigestAndIncompleteOrOversizedBodies() {
        assertThrows(InvalidUpdate::class.java) {
            runBlocking { copyApk("abc".byteInputStream(), file, 3, "0".repeat(64)) {} }
        }
        for (size in listOf(0L, 4L, Long.MAX_VALUE)) {
            assertThrows(IOException::class.java) {
                runBlocking { copyApk("abc".byteInputStream(), file, size, null) {} }
            }
        }
    }

    @Test
    fun cancellationStopsCopy() {
        val bytes = ByteArray(DEFAULT_BUFFER_SIZE * 2)
        assertThrows(CancellationException::class.java) {
            runBlocking { copyApk(bytes.inputStream(), file, bytes.size.toLong(), null) { throw CancellationException() } }
        }
        assertTrue(file.length() < bytes.size)
    }
}
