package io.hibihako.app.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.history.HistoryLanguage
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
    fun restoresOnlySelectedGroupsAndPreservesUpdatePreferences() = runBlocking {
        val settings = SavedSettings(
            appearance = Appearance(ThemeMode.Dark, ThemeColorSource.Custom, 123, "旅行", ArrowDirection.Left, true),
            style = AnniversaryStyle(roundedCountdown = true, showTag = false, showBrand = false),
            view = HomeView.Calendar,
            order = EventOrder.EarliestFirst,
            history = HistoryLanguage.entries.associateWith { it.sources.last() },
            resolution = 2160,
        )
        preferences.setAutoCheck(false)
        preferences.ignoreUpdate("1.2.3")
        val updates = preferences.updateSettings.first()
        preferences.setFonts(pair)
        preferences.restore(settings, null)
        assertEquals(pair, preferences.fonts.first())
        assertEquals(settings, preferences.settingsSnapshot())

        val library = SavedFonts(FontSelection(), listOf(FontPreset("1", "Saved", pair)))
        preferences.restore(null, library)
        assertEquals(library, preferences.fontLibrary())
        assertEquals(settings, preferences.settingsSnapshot())
        preferences.restore(null, SavedFonts(FontSelection(), emptyList()))
        assertTrue(preferences.fontLibrary().presets.isEmpty())
        assertEquals(updates, preferences.updateSettings.first())
    }

    @Test
    fun sharedFontsAreListedOnceAndRemappedTogether() {
        val library = SavedFonts(pair, listOf(FontPreset("1", "Regular", pair.copy(bold = false))))
        assertEquals(pair.files, library.files)
        val restored = library.remap(mapOf("font-123.otf" to "font1.otf", "font456.ttf" to "font2.ttf"))
        assertEquals(listOf("font1.otf", "font2.ttf"), restored.files.map { it.id })
        assertEquals(pair.files.map { it.name }, restored.files.map { it.name })
        assertEquals(restored.current.copy(bold = false), restored.presets.single().selection)
    }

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
