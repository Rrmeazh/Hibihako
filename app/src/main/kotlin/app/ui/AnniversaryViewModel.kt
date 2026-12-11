package io.hibihako.app.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.hibihako.app.data.AnniversaryDatabase
import io.hibihako.app.data.AnniversaryRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal enum class SaveStatus { Idle, Saving, Saved, Failed }

internal class AnniversaryViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AnniversaryDatabase.open(application)
    private val repository = AnniversaryRepository(database)

    val records = repository.records
        .map { stored ->
            stored.map { row ->
                AnniversaryCardData(row.id, row.name, LocalDate.ofEpochDay(row.epochDay), row.tag)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val mutableSaveStatus = MutableStateFlow(SaveStatus.Idle)
    val saveStatus = mutableSaveStatus.asStateFlow()

    fun add(name: String, date: LocalDate, tag: String?) {
        if (mutableSaveStatus.value == SaveStatus.Saving) return
        mutableSaveStatus.value = SaveStatus.Saving
        viewModelScope.launch {
            try {
                repository.add(name, date, tag)
                mutableSaveStatus.value = SaveStatus.Saved
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("Hibihako", "Could not save anniversary", error)
                mutableSaveStatus.value = SaveStatus.Failed
            }
        }
    }

    fun clearSaveStatus() {
        mutableSaveStatus.value = SaveStatus.Idle
    }

    override fun onCleared() {
        database.close()
    }
}
