package io.hibihako.app.data.storage

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption

internal const val photoReferenceSize = 42
internal val fontFileName = Regex("""font-?\d+\.(ttf|otf)""")
private val photoFileName = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")

internal fun File.removeUnusedPhotos(references: List<ByteArray>) {
    val active = references.mapNotNullTo(mutableSetOf()) { it.photoName() }
    removeUnusedFiles(photoFileName, active)
}

internal fun ByteArray.photoName(): String? {
    if (size != photoReferenceSize) return null // Older records may contain JPEG bytes instead of a file reference.
    val value = decodeToString()
    return if (value.startsWith("photo:")) value.substringAfter(':').takeIf(photoFileName::matches) else null
}

internal fun File.removeUnusedFonts(preview: FontSelection, saved: List<FontSelection> = emptyList()) {
    val active = preview.files.mapTo(mutableSetOf()) { it.id }
    saved.forEach { selection -> selection.files.mapTo(active) { it.id } }
    removeUnusedFiles(fontFileName, active)
}

// Only touch regular files created by the corresponding store, never links or subdirectories.
private fun File.removeUnusedFiles(pattern: Regex, active: Set<String>) {
    if (Files.isSymbolicLink(toPath())) return
    listFiles()?.forEach { file ->
        if (file.name !in active && pattern.matches(file.name) &&
            Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS)
        ) {
            file.delete()
        }
    }
}
