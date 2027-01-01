package io.hibihako.app.ui

import android.app.Application
import android.app.NotificationManager
import android.graphics.Bitmap
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.hibihako.app.R
import io.hibihako.app.data.backup.AppBackup
import io.hibihako.app.data.database.AnniversaryDatabase
import io.hibihako.app.data.database.AnniversaryRepository
import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.database.DuplicateTagNameException
import io.hibihako.app.data.database.StoredAnniversary
import io.hibihako.app.data.database.dataMutex
import io.hibihako.app.data.history.HistoryLanguage
import io.hibihako.app.data.history.HistoryOnThisDay
import io.hibihako.app.data.history.HistorySource
import io.hibihako.app.data.preferences.AppPreferences
import io.hibihako.app.data.preferences.Appearance
import io.hibihako.app.data.preferences.ArrowDirection
import io.hibihako.app.data.preferences.EventOrder
import io.hibihako.app.data.preferences.HomeView
import io.hibihako.app.data.preferences.ThemeMode
import io.hibihako.app.data.preferences.defaultExportResolution
import io.hibihako.app.data.reminder.ReminderSettings
import io.hibihako.app.data.storage.AppCache
import io.hibihako.app.data.storage.AppFontStore
import io.hibihako.app.data.storage.AppFonts
import io.hibihako.app.data.storage.AppIconStore
import io.hibihako.app.data.storage.BackgroundImage
import io.hibihako.app.data.storage.BackgroundPhoto
import io.hibihako.app.data.storage.BackgroundPhotoStore
import io.hibihako.app.data.storage.FontSelection
import io.hibihako.app.platform.camera.CameraCapture
import io.hibihako.app.platform.reminder.ReminderScheduler
import io.hibihako.app.rendering.card.AnniversaryBackground
import io.hibihako.app.ui.state.BackupController
import io.hibihako.app.ui.state.EditStatus
import io.hibihako.app.ui.state.TagEditStatus
import io.hibihako.app.ui.state.UpdateController
import io.hibihako.app.ui.state.sortedByDate
import io.hibihako.app.ui.state.toCardData
import io.hibihako.app.ui.text.ChineseConverter
import io.hibihako.app.ui.text.ChineseSearch
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class AnniversaryViewModel(application: Application, state: SavedStateHandle) : AndroidViewModel(application) {
    private val repository = AnniversaryRepository(AnniversaryDatabase.open(application))
    private val photos = BackgroundPhotoStore(application)
    private val preferences = AppPreferences(application)
    private val history = HistoryOnThisDay(application)

    val eventOrder = preferences.eventOrder.stateIn(viewModelScope, SharingStarted.Eagerly, EventOrder.LatestFirst)
    val records = repository.records
        .map { stored -> stored.map(StoredAnniversary::toCardData) }
        .combine(eventOrder) { cards, order -> cards.sortedByDate(order) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tags = repository.tags.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val chineseConverter = flow {
        emit(ChineseConverter { application.assets.open(it) })
    }.flowOn(Dispatchers.IO)
        .catch { Log.w("Hibihako", "Could not load Chinese dictionaries", it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val chineseSearch = records.filterNotNull()
        .map { cards -> cards.map { it.name } }
        .distinctUntilChanged()
        .combine(chineseConverter.filterNotNull(), ::ChineseSearch)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), null)

    val iconStore = AppIconStore(application)
    val camera = CameraCapture(application, state, viewModelScope)
    val fontStore = AppFontStore(application, preferences, dataMutex)

    val cache = AppCache(application.cacheDir, application.filesDir) {
        application.externalCacheDirs.filterNotNull()
    }

    init {
        viewModelScope.launch { cache.cleanAtStartup() }
        viewModelScope.launch { iconStore.load() }
        cleanStoredFiles("backgrounds") { photos.removeUnused(repository.backgroundPhotos()) }
        viewModelScope.launch { fontStore.cleanAtStartup() }
    }

    private fun cleanStoredFiles(kind: String, clean: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dataMutex.withLock { clean() }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("Hibihako", "Could not clean unused $kind", error)
            }
        }
    }

    val fonts = preferences.fonts.distinctUntilChanged().map { selection ->
        try {
            fontStore.load(selection)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("Hibihako", "Could not load saved fonts", error)
            AppFonts(FontSelection(), null)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val defaultStyle = preferences.defaultStyle.stateIn(viewModelScope, SharingStarted.Eagerly, AnniversaryStyle())
    val exportResolution = preferences.exportResolution
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), defaultExportResolution)
    val appearance = preferences.appearance
        .stateIn(viewModelScope, SharingStarted.Eagerly, Appearance())
    val historySources = preferences.historySources.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val homeView = preferences.homeView.stateIn(viewModelScope, SharingStarted.Eagerly, HomeView.Grid)

    val updates = UpdateController(application, viewModelScope, preferences, ::savePreference)
    val backups = BackupController(
        AppBackup(application, repository, photos, preferences, iconStore, fontStore), viewModelScope, dataMutex,
    ) {
        ReminderScheduler.refresh(application, restored = true)
    }

    val reminderTarget = MutableStateFlow<Long?>(null)

    fun refreshReminders() {
        viewModelScope.launch { ReminderScheduler.refresh(getApplication()) }
    }

    private val mutableEditStatus = MutableStateFlow(EditStatus.Idle)
    val editStatus = mutableEditStatus.asStateFlow()
    private val mutableTagEditStatus = MutableStateFlow(TagEditStatus.Idle)
    val tagEditStatus = mutableTagEditStatus.asStateFlow()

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

    suspend fun saveIcon(icon: Bitmap?) = dataMutex.withLock { iconStore.save(icon) }

    fun setDefaultStyle(style: AnniversaryStyle) = savePreference { preferences.setDefaultStyle(style) }

    fun setExportResolution(value: Int) = savePreference { preferences.setExportResolution(value) }

    fun setHistorySource(language: HistoryLanguage, source: HistorySource) =
        savePreference { preferences.setHistorySource(language, source) }

    fun setHomeView(view: HomeView) = savePreference { preferences.setHomeView(view) }

    fun setEventOrder(order: EventOrder) = savePreference { preferences.setEventOrder(order) }

    fun setFutureArrow(direction: ArrowDirection) = savePreference { preferences.setFutureArrow(direction) }

    fun setConvertChinese(enabled: Boolean) = savePreference { preferences.setConvertChinese(enabled) }

    fun setHomeTitle(title: String) = savePreference { preferences.setHomeTitle(title) }

    suspend fun historyOn(source: HistorySource, date: LocalDate, language: HistoryLanguage) =
        history.load(source, date, language)

    fun setThemeMode(mode: ThemeMode) = savePreference { preferences.setThemeMode(mode) }

    fun setCustomThemeColor(color: Int) = savePreference { preferences.setCustomThemeColor(color) }

    fun useWallpaperColor() = savePreference { preferences.useWallpaperColor() }

    private fun savePreference(save: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                dataMutex.withLock { save() }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("Hibihako", "Could not save preference", error)
                Toast.makeText(getApplication(), R.string.save_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    suspend fun saveStyle(id: Long, style: AnniversaryStyle, background: AnniversaryBackground?) {
        val photo = background?.photo?.let { BackgroundPhoto.fullSize(getApplication(), it) }
        dataMutex.withLock {
            withContext(NonCancellable) {
                val reference = photo?.let { photos.write(it) }
                val previous = try {
                    repository.saveStyle(id, style, background != null, background?.color, reference)
                } catch (error: Exception) {
                    photos.remove(reference)
                    throw error
                }
                photos.remove(previous)
            }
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

    fun save(id: Long?, name: String, date: LocalDate, tag: String?, reminder: ReminderSettings) {
        changeAnniversary(EditStatus.Saved) {
            repository.save(id, name, date, tag, defaultStyle.value, reminder)
        }
    }

    fun delete(id: Long) {
        changeAnniversary(EditStatus.Deleted) {
            withContext(NonCancellable) {
                photos.remove(repository.delete(id))
                getApplication<Application>().getSystemService(NotificationManager::class.java)
                    .cancel(id.toString(), R.drawable.ic_reminder)
            }
        }
    }

    private fun changeAnniversary(success: EditStatus, change: suspend () -> Unit) {
        if (mutableEditStatus.value == EditStatus.Working) return
        mutableEditStatus.value = EditStatus.Working
        viewModelScope.launch {
            try {
                withContext(NonCancellable) {
                    dataMutex.withLock { change() }
                    ReminderScheduler.refresh(getApplication())
                }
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
        camera.clear()
        backups.discardPendingRestore()
    }
}
