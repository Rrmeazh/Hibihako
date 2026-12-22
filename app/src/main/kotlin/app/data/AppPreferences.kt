package io.hibihako.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.appPreferences by preferencesDataStore(name = "settings")

internal const val defaultExportResolution = 1080
internal val exportResolutions = listOf(720, 1080, 1440, 2160, 3072)
internal const val defaultThemeColor = 0xFF3F654E.toInt()

internal enum class ThemeMode { System, Light, Dark }
internal enum class ThemeColorSource { Custom, Wallpaper }
internal enum class HomeView { List, Grid, Calendar }

private val defaultThemeColorSource = ThemeColorSource.Wallpaper

internal data class Appearance(
    val mode: ThemeMode = ThemeMode.System,
    val colorSource: ThemeColorSource = defaultThemeColorSource,
    val customColor: Int = defaultThemeColor,
)

internal class AppPreferences(context: Context) {
    private val store = context.applicationContext.appPreferences
    private val exportResolutionKey = intPreferencesKey("export_resolution")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val themeColorKey = stringPreferencesKey("theme_color")
    private val customThemeColorKey = intPreferencesKey("custom_theme_color")
    private val historySourceKey = stringPreferencesKey("history_source")
    private val homeViewKey = stringPreferencesKey("home_view")

    private val preferences = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }

    val exportResolution = preferences.map { it[exportResolutionKey] ?: defaultExportResolution }
    val homeView = preferences.map { values ->
        HomeView.entries.firstOrNull { it.name == values[homeViewKey] } ?: HomeView.List
    }
    val historySource = preferences.map { values ->
        HistorySource.entries.firstOrNull { it.storageKey == values[historySourceKey] } ?: HistorySource.Baidu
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
        )
    }

    suspend fun setExportResolution(value: Int) {
        require(value in exportResolutions)
        store.edit { it[exportResolutionKey] = value }
    }

    suspend fun setHistorySource(source: HistorySource) {
        store.edit { it[historySourceKey] = source.storageKey }
    }

    suspend fun setHomeView(view: HomeView) {
        store.edit { it[homeViewKey] = view.name }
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
