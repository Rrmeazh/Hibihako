package io.hibihako.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.appPreferences by preferencesDataStore(name = "settings")

internal const val defaultExportResolution = 1080
internal val exportResolutions = listOf(720, 1080, 1440, 2160, 3072)

internal class AppPreferences(context: Context) {
    private val store = context.applicationContext.appPreferences
    private val exportResolutionKey = intPreferencesKey("export_resolution")

    val exportResolution = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it[exportResolutionKey] ?: defaultExportResolution }

    suspend fun setExportResolution(value: Int) {
        require(value in exportResolutions)
        store.edit { it[exportResolutionKey] = value }
    }
}
