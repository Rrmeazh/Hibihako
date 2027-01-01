package io.hibihako.app.data.storage

import java.io.File
import java.nio.file.Files
import java.util.UUID
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StoredFileCleanupTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun keepsReferencedPhotosAndIgnoresLegacyImageBytes() {
        val current = temp.newFile(UUID.randomUUID().toString())
        val orphan = temp.newFile(UUID.randomUUID().toString())
        val unknown = temp.newFile("other.png")
        val reference = "photo:${current.name}".encodeToByteArray()
        temp.root.removeUnusedPhotos(listOf(reference, reference, byteArrayOf(1, 2, 3)))
        assertTrue(current.exists())
        assertFalse(orphan.exists())
        assertTrue(unknown.exists())
        temp.root.removeUnusedPhotos(emptyList())
        assertFalse(current.exists())
    }

    @Test
    fun keepsBothFontRolesAndCleansUpAfterSystemReset() {
        val primary = temp.newFile("font123.ttf")
        val fallback = temp.newFile("font456.otf")
        val stale = temp.newFile("font789.ttf")
        val other = temp.newFile("personal.ttf")
        temp.root.removeUnusedFonts(FontSelection(FontFile(primary.name, "a"), FontFile(fallback.name, "b")))
        assertTrue(primary.exists())
        assertTrue(fallback.exists())
        assertFalse(stale.exists())
        temp.root.removeUnusedFonts(FontSelection())
        assertFalse(primary.exists())
        assertFalse(fallback.exists())
        assertTrue(other.exists())
    }

    @Test
    fun keepsFontsSharedByPresetsCurrentSettingsAndAnUnsavedPreview() {
        val regular = temp.newFile("font1.otf")
        val semibold = temp.newFile("font2.otf")
        val fallback = temp.newFile("font3.ttf")
        val current = FontSelection(FontFile(regular.name, "Regular"))
        val first = current.copy(fallback = FontFile(fallback.name, "Serif"))
        val second = first.copy(primary = FontFile(semibold.name, "Semibold"))
        val system = FontSelection()
        temp.root.removeUnusedFonts(system, listOf(current, first, second))
        temp.root.removeUnusedFonts(system, listOf(current, second))
        temp.root.removeUnusedFonts(second, listOf(current))
        assertTrue(regular.exists() && semibold.exists() && fallback.exists())
        temp.root.removeUnusedFonts(system, listOf(current))
        assertTrue(regular.exists())
        assertFalse(semibold.exists() || fallback.exists())
    }

    @Test
    fun skipsLinksAndDirectoriesEvenWhenNamesMatch() {
        val directory = temp.newFolder("font1.ttf")
        val target = File(directory, "font2.ttf").apply { createNewFile() }
        val link = Files.createSymbolicLink(File(temp.root, "font3.otf").toPath(), target.toPath())
        val linkedDir = Files.createSymbolicLink(File(temp.root, "linked").toPath(), directory.toPath())
        temp.root.removeUnusedFonts(FontSelection())
        linkedDir.toFile().removeUnusedFonts(FontSelection())
        assertTrue(Files.isSymbolicLink(link))
        assertTrue(target.exists())
    }
}
