package io.hibihako.app.ui.state

import android.app.Application
import io.hibihako.app.data.preferences.AppPreferences
import io.hibihako.app.data.update.UpdateDownload
import io.hibihako.app.data.update.UpdateResult
import io.hibihako.app.data.update.checkRelease
import io.hibihako.app.data.update.downloadUpdate
import io.hibihako.app.data.update.startupUpdate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class UpdateController(
    private val application: Application,
    private val scope: CoroutineScope,
    private val preferences: AppPreferences,
    private val savePreference: (suspend () -> Unit) -> Unit,
) {
    val installedVersion by lazy {
        application.packageManager.getPackageInfo(application.packageName, 0).versionName.orEmpty()
    }
    val settings = preferences.updateSettings.stateIn(scope, SharingStarted.Eagerly, null)
    private val pendingUpdate = MutableStateFlow<UpdateResult.Available?>(null)
    val available = pendingUpdate.asStateFlow()

    // Read the saved preference once per launch, never on screen changes or recomposition.
    private val startupCheck = scope.launch {
        val saved = settings.filterNotNull().first()
        pendingUpdate.value = withContext(Dispatchers.IO) { startupUpdate(saved, installedVersion) }
    }

    fun dismiss() {
        startupCheck.cancel()
        pendingUpdate.value = null
    }

    fun setAutoCheck(enabled: Boolean) {
        if (!enabled) dismiss()
        savePreference { preferences.setAutoCheck(enabled) }
    }

    fun ignore(tag: String) {
        dismiss()
        savePreference { preferences.ignoreUpdate(tag) }
    }

    suspend fun checkForUpdates(): UpdateResult {
        dismiss()
        return checkRelease(installedVersion)
    }

    private var downloadJob: Job? = null
    private val mutableDownload = MutableStateFlow<UpdateDownload?>(null)
    val download = mutableDownload.asStateFlow()

    fun startDownload(release: UpdateResult.Available) {
        cancelDownload()
        downloadJob = scope.launch {
            downloadUpdate(application, release).collect { mutableDownload.value = it }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        mutableDownload.value = null
    }
}
