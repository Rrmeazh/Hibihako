package io.hibihako.app.ui

import android.app.Application
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.hibihako.app.R
import io.hibihako.app.data.AnniversaryDatabase
import io.hibihako.app.data.AnniversaryRepository
import io.hibihako.app.data.AppPreferences
import io.hibihako.app.data.BackgroundImage
import io.hibihako.app.data.BackgroundPhoto
import io.hibihako.app.data.BackgroundPhotoStore
import io.hibihako.app.data.DuplicateTagNameException
import io.hibihako.app.data.defaultExportResolution
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class EditStatus { Idle, Working, Saved, Deleted, Failed }
internal enum class BackgroundStatus { Idle, Saving, Failed }
internal enum class TagEditStatus { Idle, Working, Completed, Duplicate, Failed }

internal class AnniversaryViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AnniversaryDatabase.open(application)
    private val repository = AnniversaryRepository(database)
    private val photos = BackgroundPhotoStore(application)
    private val preferences = AppPreferences(application)

    val records = repository.records
        .map { stored ->
            stored.map { row ->
                AnniversaryCardData(
                    row.id, row.name, LocalDate.ofEpochDay(row.epochDay), row.tag,
                    row.backgroundColor, row.hasBackgroundPhoto,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tags = repository.tags.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val exportResolution = preferences.exportResolution
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), defaultExportResolution)

    private val mutableEditStatus = MutableStateFlow(EditStatus.Idle)
    val editStatus = mutableEditStatus.asStateFlow()
    private val mutableBackgroundStatus = MutableStateFlow(BackgroundStatus.Idle)
    val backgroundStatus = mutableBackgroundStatus.asStateFlow()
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
                change()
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

    fun backgroundPhoto(id: Long): Flow<BackgroundImage?> = repository.backgroundPhoto(id)
        .distinctUntilChanged { previous, next -> previous.contentEquals(next) }
        .map { reference ->
            try {
                reference?.let { photos.load(it) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("Hibihako", "Could not load saved background", error)
                null
            }
        }

    fun setExportResolution(value: Int) {
        viewModelScope.launch {
            try {
                preferences.setExportResolution(value)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("Hibihako", "Could not save export resolution", error)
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

    private fun changeBackground(change: suspend () -> Unit) {
        if (mutableBackgroundStatus.value == BackgroundStatus.Saving) return
        mutableBackgroundStatus.value = BackgroundStatus.Saving
        viewModelScope.launch {
            try {
                change()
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
                change()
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
        database.close()
    }
}
