package io.hibihako.app.data.storage

import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppCacheTest {
    @get:Rule val temp = TemporaryFolder()
    private val cache by lazy {
        AppCache(File(temp.root, "cache"), File(temp.root, "files")) { listOf(File(temp.root, "external")) }
    }

    private fun sample(path: String) = File(temp.root, path).apply {
        requireNotNull(parentFile).mkdirs()
        writeText("test")
    }

    @Test
    fun startupRemovesEvenFreshSharesAndAbandonedDraftsOnly() = runBlocking {
        val stale = listOf(
            sample("cache/shared_images/recent.png"), sample("cache/updates/old.apk"),
            sample("cache/fonts/font1.ttf"),
            sample("cache/restore-123/sub/photo.image"),
        )
        val retained = listOf(
            sample("files/history-baidu.json"), sample("cache/other.bin"), sample("external/foo"),
            sample("files/fonts/font1.ttf"), sample("cache/anniversaries.db.lck"),
        )
        assertEquals(16L, cache.cleanAtStartup().removed)
        assertTrue(stale.none(File::exists))
        assertFalse(File(temp.root, "cache/restore-123").exists())
        assertTrue(retained.all(File::exists))
    }

    @Test
    fun cameraCleanupKeepsRestoredPreviewAndPendingRetake() = runBlocking {
        val abandoned = sample("cache/camera/abandoned.jpg")
        val preview = sample("cache/camera/preview.jpg")
        val retake = AppCache.createDraft { sample("cache/camera/retake.jpg") }
        AppCache.retain(preview)
        try {
            assertEquals(4L, cache.cleanAtStartup().removed)
            assertFalse(abandoned.exists())
            assertEquals(0L, cache.scan(setOf(CacheKind.Other)).removed)
            assertTrue(preview.exists())
            assertTrue(retake.exists())
        } finally {
            AppCache.release(retake)
            AppCache.release(preview)
        }
        assertEquals(8L, cache.scan().sizes[CacheKind.Other])
        assertEquals(8L, cache.scan(setOf(CacheKind.Other)).removed)
    }

    @Test
    fun reportsAllSourcesAndClearsOnlySelectedGroups() = runBlocking {
        val history = listOf(
            sample("files/history-baidu.json"), sample("files/history-xiaoxiao.json.bak"),
            sample("files/history-wikimedia.json.new"),
            sample("files/history-wikimedia-zh-Hant.json"), sample("files/history-hongkongstory-zh-Hant.json"),
            sample("files/history-wikimedia-en.json"), sample("files/history-muffinlabs-en.json.bak"),
            sample("files/history-byabbe-en.json.new"),
        )
        val other = listOf(sample("external/thumbs/image"), sample("cache/nested/cache"))
        val share = sample("cache/shared_images/test.png")
        val usage = cache.scan()
        assertEquals(32L, usage.sizes[CacheKind.History])
        assertEquals(8L, usage.sizes[CacheKind.Other])
        assertEquals(4L, usage.sizes[CacheKind.Shares])
        assertEquals(44L, usage.sizes.values.sum())
        val cleared = cache.scan(setOf(CacheKind.History))
        assertEquals(32L, cleared.removed)
        assertTrue(history.none(File::exists))
        assertTrue(other.all(File::exists))
        assertTrue(share.exists())
        assertEquals(12L, cache.scan(CacheKind.entries.toSet()).removed)
        assertEquals(0L, cache.scan().sizes.values.sum())
    }

    @Test
    fun skipsLocksLinksAndPersistentUserData() = runBlocking {
        val protected = listOf(
            "files/background_photos/photo", "files/fonts/font.ttf", "files/app-icon.png",
            "files/datastore/settings.preferences_pb", "files/history-personal.json", "files/backup.json",
            "databases/anniversaries.db", "cache/anniversaries.db.lck", "cache/store.lock", "external/.nomedia",
        ).map(::sample)
        Files.createSymbolicLink(File(temp.root, "cache/fonts").toPath(), File(temp.root, "files/fonts").toPath())
        Files.createSymbolicLink(File(temp.root, "external/icon").toPath(), protected[2].toPath())
        assertEquals(0L, cache.scan().sizes.values.sum())
        assertEquals(0L, cache.scan(CacheKind.entries.toSet()).removed)
        assertTrue(protected.all(File::exists))
    }

    @Test
    fun unavailableExternalStorageStillAllowsInternalCleanup() = runBlocking {
        val local = AppCache(File(temp.root, "cache"), File(temp.root, "files")) { throw SecurityException() }
        sample("cache/other.tmp")
        assertFalse(local.cleanAtStartup().incomplete)
        val result = local.scan(setOf(CacheKind.Other))
        assertTrue(result.incomplete)
        assertEquals(4L, result.removed)
    }

    @Test
    fun keepsActivePreviewsAndRestoreDirectoriesUntilRelease() = runBlocking {
        val draft = AppCache.createDraft { sample("cache/fonts/font.ttf") }
        val apk = AppCache.createDraft { sample("cache/updates/active.apk") }
        val restore = AppCache.createDraft { requireNotNull(sample("cache/restore-42/photo.image").parentFile) }
        try {
            assertEquals(0L, cache.cleanAtStartup().removed)
            assertEquals(0L, cache.scan(CacheKind.entries.toSet()).removed)
            assertTrue(draft.exists())
            assertTrue(apk.exists())
            assertTrue(File(restore, "photo.image").exists())
        } finally {
            AppCache.release(draft)
            AppCache.release(apk)
            AppCache.release(restore)
        }
        val share = sample("cache/shared_images/preview.png")
        assertEquals(12L, cache.scan().sizes[CacheKind.Other])
        assertEquals(12L, cache.scan(setOf(CacheKind.Other)).removed)
        assertFalse(draft.exists())
        assertFalse(restore.exists())
        assertTrue(share.exists())
    }
}
