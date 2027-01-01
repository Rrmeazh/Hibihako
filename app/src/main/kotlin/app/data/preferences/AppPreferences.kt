package io.hibihako.app.data.preferences

import android.content.Context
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
import kotlinx.coroutines.flow.catch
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

internal class AppPreferences(context: Context) {
    private val store = context.applicationContext.appPreferences
    private val primaryFontKey = stringPreferencesKey("primary_font")
    private val fallbackFontKey = stringPreferencesKey("fallback_font")
    private val boldFontKey = booleanPreferencesKey("bold_font")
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

    // An IO error must not be mistaken for a user choosing system fonts.
    suspend fun savedFonts(): FontSelection = store.data.first().readFonts(strict = true)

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

    suspend fun setFonts(selection: FontSelection) {
        store.edit { values ->
            fun writeFont(key: Preferences.Key<String>, font: FontFile?) {
                if (font == null) values.remove(key) else values[key] = "${font.id}/${font.name}"
            }
            writeFont(primaryFontKey, selection.primary)
            writeFont(fallbackFontKey, selection.fallback)
            if (selection.bold) values[boldFontKey] = true else values.remove(boldFontKey)
        }
    }

    val defaultStyle = preferences.map { values ->
        val defaults = AnniversaryStyle()
        AnniversaryStyle(
            roundedCountdown = values[roundedKey] ?: defaults.roundedCountdown,
            showTag = values[showTagKey] ?: defaults.showTag,
            showBrand = values[showBrandKey] ?: defaults.showBrand,
        )
    }

    suspend fun setDefaultStyle(style: AnniversaryStyle) {
        store.edit {
            it[roundedKey] = style.roundedCountdown
            it[showTagKey] = style.showTag
            it[showBrandKey] = style.showBrand
        }
    }

    val exportResolution = preferences.map { it[exportResolutionKey] ?: defaultExportResolution }
    val updateSettings = preferences.map { values ->
        UpdateSettings(enabled = values[autoCheckKey] ?: true, ignoredVersion = values[ignoredVersionKey])
    }
    val homeView = preferences.map { values ->
        HomeView.entries.firstOrNull { it.name == values[homeViewKey] } ?: HomeView.Grid
    }
    val eventOrder = preferences.map { values ->
        EventOrder.entries.firstOrNull { it.name == values[eventOrderKey] } ?: EventOrder.LatestFirst
    }
    val historySources = preferences.map { values ->
        HistoryLanguage.entries.associateWith { it.selectedSource(values[it.sourceKey]) }
    }
    val appearance = preferences.map { values ->
        Appearance(
            mode = ThemeMode.entries.firstOrNull { it.name == values[themeModeKey] } ?: ThemeMode.System,
            colorSource = when (values[themeColorKey]) {
                null -> defaultThemeColorSource
                ThemeColorSource.Wallpaper.name -> ThemeColorSource.Wallpaper
                else -> ThemeColorSource.Custom
            },
            customColor = values.readCustomThemeColor(),
            homeTitle = values[homeTitleKey],
            futureArrow = ArrowDirection.entries.firstOrNull { it.name == values[futureArrowKey] } ?: ArrowDirection.Right,
            convertChinese = values[convertChineseKey] ?: false,
        )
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
