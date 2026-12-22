package io.hibihako.app.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.hibihako.app.R
import io.hibihako.app.data.AnniversaryBackup
import io.hibihako.app.data.AnniversaryDatabase
import io.hibihako.app.data.AnniversaryRepository
import io.hibihako.app.data.AppPreferences
import io.hibihako.app.data.Appearance
import io.hibihako.app.data.BackgroundImage
import io.hibihako.app.data.BackgroundPhoto
import io.hibihako.app.data.BackgroundPhotoStore
import io.hibihako.app.data.DuplicateTagNameException
import io.hibihako.app.data.HistoryOnThisDay
import io.hibihako.app.data.HistorySource
import io.hibihako.app.data.HomeView
import io.hibihako.app.data.InvalidBackupException
import io.hibihako.app.data.PreparedBackup
import io.hibihako.app.data.ThemeMode
import io.hibihako.app.data.defaultExportResolution
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal enum class EditStatus { Idle, Working, Saved, Deleted, Failed }
internal enum class BackgroundStatus { Idle, Saving, Failed }
internal enum class TagEditStatus { Idle, Working, Completed, Duplicate, Failed }

internal sealed interface BackupStatus {
    data object Idle : BackupStatus
    data object Exporting : BackupStatus
    data object Reading : BackupStatus
    data object Restoring : BackupStatus
    data class Ready(val backup: PreparedBackup) : BackupStatus
    data class Message(@StringRes val text: Int, val restored: Boolean = false) : BackupStatus
}

internal class AnniversaryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AnniversaryRepository(AnniversaryDatabase.open(application))
    private val photos = BackgroundPhotoStore(application)
    private val preferences = AppPreferences(application)
    private val history = HistoryOnThisDay(application)
    private val backup = AnniversaryBackup(application, repository, photos)

    private companion object {
        // A photo must remain available while a backup reads the corresponding database snapshot.
        val dataMutex = Mutex()
    }

    val records = repository.records
        .map { stored ->
            stored.map { row ->
                AnniversaryCardData(
                    row.id, row.name, LocalDate.ofEpochDay(row.epochDay), row.tag,
                    row.backgroundColor, row.hasBackgroundPhoto, row.note,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tags = repository.tags.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val exportResolution = preferences.exportResolution
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), defaultExportResolution)
    val appearance = preferences.appearance
        .stateIn(viewModelScope, SharingStarted.Eagerly, Appearance())
    val historySource = preferences.historySource.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val homeView = preferences.homeView.stateIn(viewModelScope, SharingStarted.Eagerly, HomeView.List)

    private val mutableEditStatus = MutableStateFlow(EditStatus.Idle)
    val editStatus = mutableEditStatus.asStateFlow()
    private val mutableBackgroundStatus = MutableStateFlow(BackgroundStatus.Idle)
    val backgroundStatus = mutableBackgroundStatus.asStateFlow()
    private val mutableTagEditStatus = MutableStateFlow(TagEditStatus.Idle)
    val tagEditStatus = mutableTagEditStatus.asStateFlow()
    private val mutableBackupStatus = MutableStateFlow<BackupStatus>(BackupStatus.Idle)
    val backupStatus = mutableBackupStatus.asStateFlow()

    fun exportBackup(uri: Uri) {
        if (mutableBackupStatus.value != BackupStatus.Idle) return
        runBackup(BackupStatus.Exporting, R.string.backup_export_failed) {
            dataMutex.withLock { backup.export(uri) }
            BackupStatus.Message(R.string.backup_exported)
        }
    }

    fun readBackup(uri: Uri) {
        if (mutableBackupStatus.value != BackupStatus.Idle) return
        runBackup(BackupStatus.Reading, R.string.backup_read_failed) {
            BackupStatus.Ready(backup.prepareRestore(uri))
        }
    }

    fun confirmRestore() {
        val prepared = (mutableBackupStatus.value as? BackupStatus.Ready)?.backup ?: return
        runBackup(BackupStatus.Restoring, R.string.backup_restore_failed) {
            try {
                dataMutex.withLock { backup.restore(prepared) }
                BackupStatus.Message(R.string.backup_restored, restored = true)
            } finally {
                withContext(NonCancellable + Dispatchers.IO) { prepared.discard() }
            }
        }
    }

    fun cancelRestore() {
        val prepared = (mutableBackupStatus.value as? BackupStatus.Ready)?.backup ?: return
        mutableBackupStatus.value = BackupStatus.Idle
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable + Dispatchers.IO) { prepared.discard() }
        }
    }

    fun clearBackupMessage() {
        if (mutableBackupStatus.value is BackupStatus.Message) mutableBackupStatus.value = BackupStatus.Idle
    }

    private fun runBackup(
        status: BackupStatus,
        @StringRes failure: Int,
        action: suspend () -> BackupStatus,
    ) {
        mutableBackupStatus.value = status
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            mutableBackupStatus.value = try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (_: InvalidBackupException) {
                BackupStatus.Message(R.string.backup_invalid)
            } catch (error: Exception) {
                Log.e("Hibihako", "Backup operation failed", error)
                BackupStatus.Message(failure)
            }
        }
    }

    fun saveTag(id: Long?, name: String) {
        changeTag { repository.saveTag(id, name.trim()) }
    }

    fun deleteTag(id: Long) {
        changeTag { repository.deleteTag(id) }
    }

    fun clearTagEditStatus() {
        mutableTagEditStatus.value = TagEditStatus.Idle
    }

    private fun changeTag(change: suspend () -> Unit) {
        if (mutableTagEditStatus.value == TagEditStatus.Working) return
        mutableTagEditStatus.value = TagEditStatus.Working
        viewModelScope.launch {
            try {
                dataMutex.withLock { change() }
                mutableTagEditStatus.value = TagEditStatus.Completed
            } catch (error: CancellationException) {
                throw error
            } catch (_: DuplicateTagNameException) {
                mutableTagEditStatus.value = TagEditStatus.Duplicate
            } catch (error: Exception) {
                Log.e("Hibihako", "Could not change tag", error)
                mutableTagEditStatus.value = TagEditStatus.Failed
            }
        }
    }

    fun backgroundPhoto(id: Long): Flow<Result<BackgroundImage>?> = repository.backgroundPhoto(id)
        .distinctUntilChanged { previous, next -> previous.contentEquals(next) }
        .map { reference ->
            if (reference == null) return@map null
            try {
                Result.success(photos.load(reference) ?: throw IOException("Invalid saved background"))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("Hibihako", "Could not load saved background", error)
                Result.failure(error)
            }
        }

    fun setExportResolution(value: Int) = savePreference { preferences.setExportResolution(value) }

    fun setHistorySource(source: HistorySource) = savePreference { preferences.setHistorySource(source) }

    fun setHomeView(view: HomeView) = savePreference { preferences.setHomeView(view) }

    suspend fun historyOn(source: HistorySource, date: LocalDate) = history.load(source, date)

    fun setThemeMode(mode: ThemeMode) = savePreference { preferences.setThemeMode(mode) }

    fun setCustomThemeColor(color: Int) = savePreference { preferences.setCustomThemeColor(color) }

    fun useWallpaperColor() = savePreference { preferences.useWallpaperColor() }

    private fun savePreference(save: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                save()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("Hibihako", "Could not save preference", error)
                Toast.makeText(getApplication(), R.string.save_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun setBackgroundColor(id: Long, color: Int?) {
        changeBackground {
            withContext(NonCancellable) {
                photos.remove(repository.setBackground(id, color, null))
            }
        }
    }

    fun setBackgroundPhoto(id: Long, image: BackgroundImage) {
        changeBackground {
            val fullPhoto = BackgroundPhoto.fullSize(getApplication(), image)
            withContext(NonCancellable) {
                val reference = photos.write(fullPhoto)
                val previous = try {
                    repository.setBackground(id, null, reference)
                } catch (error: Exception) {
                    photos.remove(reference)
                    throw error
                }
                photos.remove(previous)
            }
        }
    }

    fun clearBackgroundError() {
        if (mutableBackgroundStatus.value == BackgroundStatus.Failed) {
            mutableBackgroundStatus.value = BackgroundStatus.Idle
        }
    }

    suspend fun saveNote(id: Long, note: String): Boolean = try {
        dataMutex.withLock { repository.setNote(id, note) }
        true
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.e("Hibihako", "Could not save anniversary note", error)
        false
    }

    private fun changeBackground(change: suspend () -> Unit) {
        if (mutableBackgroundStatus.value == BackgroundStatus.Saving) return
        mutableBackgroundStatus.value = BackgroundStatus.Saving
        viewModelScope.launch {
            try {
                dataMutex.withLock { change() }
                mutableBackgroundStatus.value = BackgroundStatus.Idle
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("Hibihako", "Could not change background", error)
                mutableBackgroundStatus.value = BackgroundStatus.Failed
            }
        }
    }

    fun save(id: Long?, name: String, date: LocalDate, tag: String?) {
        changeAnniversary(EditStatus.Saved) { repository.save(id, name, date, tag) }
    }

    fun delete(id: Long) {
        changeAnniversary(EditStatus.Deleted) {
            withContext(NonCancellable) {
                photos.remove(repository.delete(id))
            }
        }
    }

    private fun changeAnniversary(success: EditStatus, change: suspend () -> Unit) {
        if (mutableEditStatus.value == EditStatus.Working) return
        mutableEditStatus.value = EditStatus.Working
        viewModelScope.launch {
            try {
                dataMutex.withLock { change() }
                mutableEditStatus.value = success
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("Hibihako", "Could not change anniversary", error)
                mutableEditStatus.value = EditStatus.Failed
            }
        }
    }

    fun clearEditStatus() {
        mutableEditStatus.value = EditStatus.Idle
    }

    override fun onCleared() {
        (mutableBackupStatus.value as? BackupStatus.Ready)?.backup?.discard()
    }
}
