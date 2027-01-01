package io.hibihako.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.history.HistoryLanguage
import io.hibihako.app.data.history.HistorySource
import io.hibihako.app.data.storage.FontFile
import io.hibihako.app.data.storage.FontSelection
import io.hibihako.app.data.storage.fontFileName
import io.hibihako.app.data.update.UpdateSettings
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.appPreferences by preferencesDataStore(name = "settings")

internal const val defaultExportResolution = 1080
internal val exportResolutions = listOf(720, 1080, 1440, 2160, 3072)
internal const val defaultThemeColor = 0xFF3F654E.toInt()

internal enum class ThemeMode { System, Light, Dark }
internal enum class ThemeColorSource { Custom, Wallpaper }
internal enum class HomeView { Grid, List, Calendar }
internal enum class EventOrder { LatestFirst, EarliestFirst }
internal enum class ArrowDirection { Right, Left }

private val defaultThemeColorSource = ThemeColorSource.Wallpaper

// The original unqualified key belongs to the Chinese edition.
internal val HistoryLanguage.sourceKey
    get() = stringPreferencesKey(if (this == HistoryLanguage.Chinese) "history_source" else "history_source_$code")

internal data class Appearance(
    val mode: ThemeMode = ThemeMode.System,
    val colorSource: ThemeColorSource = defaultThemeColorSource,
    val customColor: Int = defaultThemeColor,
    val homeTitle: String? = null,
    val futureArrow: ArrowDirection = ArrowDirection.Right,
    val convertChinese: Boolean = false,
)

internal data class SavedSettings(
    val appearance: Appearance = Appearance(),
    val style: AnniversaryStyle = AnniversaryStyle(),
    val resolution: Int = defaultExportResolution,
    val view: HomeView = HomeView.Grid,
    val order: EventOrder = EventOrder.LatestFirst,
    val history: Map<HistoryLanguage, HistorySource> = emptyMap(),
)

internal data class SavedFonts(val current: FontSelection, val presets: List<FontPreset>) {
    val files get() = (current.files + presets.flatMap { it.selection.files }).distinctBy { it.id }

    fun remap(ids: Map<String, String>): SavedFonts {
        fun FontFile.remap() = copy(id = ids.getValue(id))
        fun FontSelection.remap() = copy(primary = primary?.remap(), fallback = fallback?.remap())
        return SavedFonts(current.remap(), presets.map { it.copy(selection = it.selection.remap()) })
    }
}

internal class AppPreferences(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.appPreferences)

    private val primaryFontKey = stringPreferencesKey("primary_font")
    private val fallbackFontKey = stringPreferencesKey("fallback_font")
    private val boldFontKey = booleanPreferencesKey("bold_font")
    private val fontPresetsKey = stringPreferencesKey("font_presets")
    private val roundedKey = booleanPreferencesKey("detail_rounded_countdown")
    private val showTagKey = booleanPreferencesKey("detail_show_tag")
    private val showBrandKey = booleanPreferencesKey("detail_show_brand")
    private val exportResolutionKey = intPreferencesKey("export_resolution")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val themeColorKey = stringPreferencesKey("theme_color")
    private val customThemeColorKey = intPreferencesKey("custom_theme_color")
    private val homeViewKey = stringPreferencesKey("home_view")
    private val eventOrderKey = stringPreferencesKey("event_order")
    private val futureArrowKey = stringPreferencesKey("future_arrow")
    private val convertChineseKey = booleanPreferencesKey("convert_chinese")
    private val homeTitleKey = stringPreferencesKey("home_title")
    private val autoCheckKey = booleanPreferencesKey("auto_check_updates")
    private val ignoredVersionKey = stringPreferencesKey("ignored_update_version")

    private val preferences = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }

    val fonts = preferences.map { it.readFonts() }

    val fontPresets: Flow<List<FontPreset>?> = store.data.map { it[fontPresetsKey] }
        .distinctUntilChanged()
        .map<String?, List<FontPreset>?>(::decodeFontPresets)
        .catch { emit(null) }

    // Read all references from one snapshot. Never treat a read failure as an empty list.
    suspend fun fontLibrary(): SavedFonts {
        val values = store.data.first()
        return SavedFonts(values.readFonts(strict = true), decodeFontPresets(values[fontPresetsKey]))
    }

    suspend fun savedFonts(): List<FontSelection> = fontLibrary().let { library ->
        listOf(library.current) + library.presets.map { it.selection }
    }

    suspend fun addFontPreset(name: String, selection: FontSelection) = editPresets {
        add(FontPreset(UUID.randomUUID().toString(), name.trim(), selection))
    }

    suspend fun renameFontPreset(id: String, name: String) = editPresets {
        val index = indexOfFirst { it.id == id }
        this[index] = this[index].copy(name = name.trim())
    }

    suspend fun deleteFontPreset(id: String) = editPresets {
        check(removeAll { it.id == id })
    }

    private suspend fun editPresets(change: MutableList<FontPreset>.() -> Unit) {
        store.edit { values ->
            val presets = decodeFontPresets(values[fontPresetsKey]).toMutableList()
            presets.change()
            require(presets.none { it.name.isBlank() } && presets.distinctBy { it.name }.size == presets.size)
            if (presets.isEmpty()) values.remove(fontPresetsKey) else values[fontPresetsKey] = presets.encodeFontPresets()
        }
    }

    private fun Preferences.readFonts(strict: Boolean = false): FontSelection {
        fun readFont(key: Preferences.Key<String>): FontFile? {
            val value = this[key] ?: return null
            val id = value.substringBefore('/')
            if (strict) check(id != value && fontFileName.matches(id)) { "Invalid stored font reference" }
            if (!id.startsWith("font") || id == value) return null
            return FontFile(id, value.substringAfter('/'))
        }
        return FontSelection(readFont(primaryFontKey), readFont(fallbackFontKey), bold = this[boldFontKey] ?: false)
    }

    private fun MutablePreferences.writeFonts(selection: FontSelection) {
        fun writeFont(key: Preferences.Key<String>, font: FontFile?) {
            if (font == null) remove(key) else this[key] = "${font.id}/${font.name}"
        }
        writeFont(primaryFontKey, selection.primary)
        writeFont(fallbackFontKey, selection.fallback)
        if (selection.bold) this[boldFontKey] = true else remove(boldFontKey)
    }

    suspend fun setFonts(selection: FontSelection) {
        store.edit { it.writeFonts(selection) }
    }

    private fun Preferences.readStyle(): AnniversaryStyle {
        val defaults = AnniversaryStyle()
        return AnniversaryStyle(
            roundedCountdown = this[roundedKey] ?: defaults.roundedCountdown,
            showTag = this[showTagKey] ?: defaults.showTag,
            showBrand = this[showBrandKey] ?: defaults.showBrand,
        )
    }

    private fun MutablePreferences.writeStyle(style: AnniversaryStyle) {
        this[roundedKey] = style.roundedCountdown
        this[showTagKey] = style.showTag
        this[showBrandKey] = style.showBrand
    }

    val defaultStyle = preferences.map { it.readStyle() }

    suspend fun setDefaultStyle(style: AnniversaryStyle) {
        store.edit { it.writeStyle(style) }
    }

    val exportResolution = preferences.map { it[exportResolutionKey] ?: defaultExportResolution }
    val updateSettings = preferences.map { values ->
        UpdateSettings(enabled = values[autoCheckKey] ?: true, ignoredVersion = values[ignoredVersionKey])
    }
    private fun Preferences.readSettings() = SavedSettings(
        appearance = Appearance(
            mode = ThemeMode.entries.firstOrNull { it.name == this[themeModeKey] } ?: ThemeMode.System,
            colorSource = when (this[themeColorKey]) {
                null -> defaultThemeColorSource
                ThemeColorSource.Wallpaper.name -> ThemeColorSource.Wallpaper
                else -> ThemeColorSource.Custom
            },
            customColor = readCustomThemeColor(),
            homeTitle = this[homeTitleKey],
            futureArrow = ArrowDirection.entries.firstOrNull { it.name == this[futureArrowKey] } ?: ArrowDirection.Right,
            convertChinese = this[convertChineseKey] ?: false,
        ),
        style = readStyle(),
        resolution = this[exportResolutionKey] ?: defaultExportResolution,
        view = HomeView.entries.firstOrNull { it.name == this[homeViewKey] } ?: HomeView.Grid,
        order = EventOrder.entries.firstOrNull { it.name == this[eventOrderKey] } ?: EventOrder.LatestFirst,
        history = HistoryLanguage.entries.associateWith { it.selectedSource(this[it.sourceKey]) },
    )

    private val settings = preferences.map { it.readSettings() }
    val homeView = settings.map { it.view }
    val eventOrder = settings.map { it.order }
    val historySources = settings.map { it.history }
    val appearance = settings.map { it.appearance }

    suspend fun settingsSnapshot() = store.data.first().readSettings()

    // Apply both groups in one DataStore edit. Only the selected groups are touched.
    suspend fun restore(settings: SavedSettings?, fonts: SavedFonts?) {
        store.edit { values ->
            if (settings != null) {
                val appearance = settings.appearance
                values[themeModeKey] = appearance.mode.name
                values[themeColorKey] = appearance.colorSource.name
                values[customThemeColorKey] = appearance.customColor
                values[futureArrowKey] = appearance.futureArrow.name
                values[convertChineseKey] = appearance.convertChinese
                val title = appearance.homeTitle
                if (title == null) values.remove(homeTitleKey) else values[homeTitleKey] = title
                values.writeStyle(settings.style)
                values[exportResolutionKey] = settings.resolution
                values[homeViewKey] = settings.view.name
                values[eventOrderKey] = settings.order.name
                for (language in HistoryLanguage.entries) {
                    values[language.sourceKey] = (settings.history[language] ?: language.sources.first()).storageKey
                }
            }
            if (fonts != null) {
                values.writeFonts(fonts.current)
                if (fonts.presets.isEmpty()) values.remove(fontPresetsKey)
                else values[fontPresetsKey] = fonts.presets.encodeFontPresets()
            }
        }
    }

    suspend fun setAutoCheck(enabled: Boolean) {
        store.edit { it[autoCheckKey] = enabled }
    }

    suspend fun ignoreUpdate(tag: String) {
        store.edit { it[ignoredVersionKey] = tag }
    }

    suspend fun setExportResolution(value: Int) {
        require(value in exportResolutions)
        store.edit { it[exportResolutionKey] = value }
    }

    suspend fun setHistorySource(language: HistoryLanguage, source: HistorySource) {
        require(source in language.sources)
        store.edit { it[language.sourceKey] = source.storageKey }
    }

    suspend fun setHomeView(view: HomeView) {
        store.edit { it[homeViewKey] = view.name }
    }

    suspend fun setEventOrder(order: EventOrder) {
        store.edit { it[eventOrderKey] = order.name }
    }

    suspend fun setFutureArrow(direction: ArrowDirection) {
        store.edit { it[futureArrowKey] = direction.name }
    }

    suspend fun setConvertChinese(enabled: Boolean) {
        store.edit { it[convertChineseKey] = enabled }
    }

    suspend fun setHomeTitle(title: String) {
        store.edit { values ->
            val name = title.trim()
            if (name.isEmpty()) values.remove(homeTitleKey) else values[homeTitleKey] = name
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setCustomThemeColor(color: Int) {
        store.edit {
            it[customThemeColorKey] = color
            it[themeColorKey] = ThemeColorSource.Custom.name
        }
    }

    suspend fun useWallpaperColor() {
        store.edit {
            it[customThemeColorKey] = it.readCustomThemeColor()
            it[themeColorKey] = ThemeColorSource.Wallpaper.name
        }
    }

    private fun Preferences.readCustomThemeColor(): Int = this[customThemeColorKey] ?: when (this[themeColorKey]) {
        "Blue" -> 0xFF365D87.toInt()
        "Warm" -> 0xFF8C4B37.toInt()
        else -> defaultThemeColor
    }
}
