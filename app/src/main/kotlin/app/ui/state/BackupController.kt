package io.hibihako.app.ui.state

import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import io.hibihako.app.R
import io.hibihako.app.data.backup.AppBackup
import io.hibihako.app.data.backup.BackupSection
import io.hibihako.app.data.backup.InvalidBackupException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class BackupController(
    private val backup: AppBackup,
    private val scope: CoroutineScope,
    private val dataMutex: Mutex,
    private val onRestored: suspend () -> Unit,
) {
    private val mutableStatus = MutableStateFlow<BackupStatus>(BackupStatus.Idle)
    val status = mutableStatus.asStateFlow()

    suspend fun estimate(sections: Set<BackupSection>) = dataMutex.withLock { backup.estimate(sections) }

    fun export(uri: Uri, sections: Set<BackupSection>) {
        if (mutableStatus.value != BackupStatus.Idle || sections.isEmpty()) return
        runBackup(BackupStatus.Exporting, R.string.backup_export_failed) {
            dataMutex.withLock { backup.export(uri, sections) }
            BackupStatus.Message(R.string.backup_exported)
        }
    }

    fun read(uri: Uri) {
        if (mutableStatus.value != BackupStatus.Idle) return
        runBackup(BackupStatus.Reading, R.string.backup_read_failed) {
            BackupStatus.Ready(backup.prepareRestore(uri))
        }
    }

    fun confirmRestore(sections: Set<BackupSection>) {
        val prepared = (mutableStatus.value as? BackupStatus.Ready)?.backup ?: return
        if (sections.isEmpty() || !prepared.summary.sections.containsAll(sections)) return
        val events = BackupSection.Events in sections
        runBackup(BackupStatus.Restoring, R.string.backup_restore_failed) {
            try {
                withContext(NonCancellable) {
                    dataMutex.withLock { backup.restore(prepared, sections) }
                    if (events) onRestored()
                }
                BackupStatus.Message(R.string.backup_restored, restored = events)
            } finally {
                withContext(NonCancellable + Dispatchers.IO) { prepared.discard() }
            }
        }
    }

    fun cancelRestore() {
        val prepared = (mutableStatus.value as? BackupStatus.Ready)?.backup ?: return
        mutableStatus.value = BackupStatus.Idle
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable + Dispatchers.IO) { prepared.discard() }
        }
    }

    fun clearMessage() {
        if (mutableStatus.value is BackupStatus.Message) mutableStatus.value = BackupStatus.Idle
    }

    private fun runBackup(
        status: BackupStatus,
        @StringRes failure: Int,
        action: suspend () -> BackupStatus,
    ) {
        mutableStatus.value = status
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            mutableStatus.value = try {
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

    fun discardPendingRestore() {
        (mutableStatus.value as? BackupStatus.Ready)?.backup?.discard()
    }
}
