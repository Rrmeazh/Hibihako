package io.hibihako.app.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.hibihako.app.data.storage.FontFile
import io.hibihako.app.data.storage.FontSelection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FontPresetsTest {
    @get:Rule val temp = TemporaryFolder()
    private val job = Job()
    private val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) {
        temp.root.resolve("settings.preferences_pb")
    }
    private val preferences = AppPreferences(store)
    private val pair = FontSelection(
        FontFile("font-123.otf", "Myriad Pro.otf"),
        FontFile("font456.ttf", "思源宋体.ttf"),
        bold = true,
    )

    @After
    fun closeStore() = runBlocking { job.cancelAndJoin() }

    @Test
    fun savesPreviewIndependentlyAndRenamesOnlyThePreset() = runBlocking {
        val current = pair.copy(fallback = null, bold = false)
        preferences.setFonts(current)
        preferences.addFontPreset("  組合 / 64  ", pair)
        preferences.addFontPreset("System", FontSelection())
        val presets = preferences.fontPresets.first()!!
        assertEquals(listOf("組合 / 64", "System"), presets.map { it.name })
        assertEquals(listOf(current, pair, FontSelection()), preferences.savedFonts())
        preferences.renameFontPreset(presets.first().id, "New")
        assertEquals(presets.first().copy(name = "New"), preferences.fontPresets.first()!!.first())
        preferences.deleteFontPreset(presets.first().id)
        assertEquals(listOf(current, FontSelection()), preferences.savedFonts())
        preferences.deleteFontPreset(presets.last().id)
        assertEquals(emptyList<FontPreset>(), preferences.fontPresets.first())
        assertEquals(current, preferences.fonts.first())
    }

    @Test
    fun rejectsBlankAndDuplicateNamesWithoutChangingExistingPresets() = runBlocking {
        preferences.addFontPreset("A", pair)
        preferences.addFontPreset("B", pair.copy(bold = false))
        val before = preferences.fontPresets.first()!!
        assertTrue(runCatching { preferences.addFontPreset("  ", pair) }.isFailure)
        assertTrue(runCatching { preferences.addFontPreset(" A ", pair) }.isFailure)
        assertTrue(runCatching { preferences.renameFontPreset(before.last().id, "A") }.isFailure)
        assertEquals(before, preferences.fontPresets.first())
    }

    @Test
    fun unreadablePresetBlocksCleanupAndEditsButDoesNotHideActiveFonts() = runBlocking {
        preferences.setFonts(pair)
        val key = stringPreferencesKey("font_presets")
        val invalid = listOf(FontPreset("1", "Preset", pair)).encodeFontPresets().replace("font456.ttf", "../bad.ttf")
        store.edit { it[key] = invalid }
        assertNull(preferences.fontPresets.first())
        assertTrue(runCatching { preferences.savedFonts() }.isFailure)
        assertTrue(runCatching { preferences.addFontPreset("New", pair) }.isFailure)
        assertEquals(invalid, store.data.first()[key])
        assertEquals(pair, preferences.fonts.first())
    }
}
