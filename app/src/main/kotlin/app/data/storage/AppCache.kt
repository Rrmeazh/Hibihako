package io.hibihako.app.data.storage

import io.hibihako.app.data.history.HistoryLanguage
import java.io.File
import java.nio.file.Files
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal enum class CacheKind { Shares, History, Other }

internal data class CacheUsage(
    val sizes: Map<CacheKind, Long>,
    val removed: Long,
    val incomplete: Boolean,
)

internal class AppCache(
    private val cacheDir: File,
    private val filesDir: File,
    private val externalDirs: () -> List<File> = { emptyList() },
) {
    companion object {
        const val shares = "shared_images"
        const val camera = "camera"
        const val updates = "updates"
        const val fonts = "fonts"
        const val restorePrefix = "restore-"
        private val mutex = Mutex()
        private val active = ConcurrentHashMap.newKeySet<File>()

        // Register drafts before making them visible to a scan, even while awaiting user input.
        suspend fun createDraft(create: () -> File): File = mutex.withLock { create().also(::retain) }

        fun retain(file: File) {
            active.add(file)
        }

        fun release(file: File) {
            active.remove(file)
        }

        suspend fun <T> withCacheFiles(block: () -> T): T = mutex.withLock { block() }
    }

    suspend fun cleanAtStartup() = scan(startup = true)

    // Count remaining bytes during the same pass, including files that could not be deleted.
    suspend fun scan(clear: Set<CacheKind> = emptySet(), startup: Boolean = false): CacheUsage = mutex.withLock {
        withContext(Dispatchers.IO) {
            val sizes = CacheKind.entries.associateWith { 0L }.toMutableMap()
            var removed = 0L
            var incomplete = false

            fun children(dir: File): Array<File> {
                if (Files.isSymbolicLink(dir.toPath()) || !dir.isDirectory) return emptyArray()
                return dir.listFiles() ?: emptyArray<File>().also { incomplete = true }
            }

            fun visit(file: File, kind: CacheKind, temporary: Boolean = false) {
                if (startup && !temporary) return
                if (file in active || Files.isSymbolicLink(file.toPath())) return
                if (file.name == ".nomedia" || file.name.endsWith(".lck") || file.name.endsWith(".lock")) return
                val deleting = startup || kind in clear
                if (file.isDirectory) {
                    children(file).forEach { visit(it, kind, temporary) }
                    if (deleting && temporary) file.delete()
                } else if (file.isFile) {
                    val bytes = file.length()
                    if (deleting) {
                        if (file.delete()) {
                            removed += bytes
                            return
                        }
                        if (!file.exists()) return
                        incomplete = true
                    }
                    sizes[kind] = sizes.getValue(kind) + bytes
                }
            }

            children(cacheDir).forEach { file ->
                val share = file.name == shares
                val temporary = share || file.name == camera || file.name == updates ||
                    file.name == fonts || file.name.startsWith(restorePrefix)
                visit(file, if (share) CacheKind.Shares else CacheKind.Other, temporary)
            }
            if (!startup) {
                // Only the history AtomicFiles are disposable under filesDir.
                for (language in HistoryLanguage.entries) {
                    for (source in language.sources) {
                        for (suffix in listOf("", ".bak", ".new")) {
                            val file = File(filesDir, language.cacheName(source) + suffix)
                            if (file.isFile) visit(file, CacheKind.History)
                        }
                    }
                }
                try {
                    externalDirs().distinct().forEach { dir ->
                        children(dir).forEach { visit(it, CacheKind.Other) }
                    }
                } catch (_: SecurityException) {
                    // Removable storage can become inaccessible during the scan.
                    incomplete = true
                }
            }
            CacheUsage(sizes, removed, incomplete)
        }
    }
}
