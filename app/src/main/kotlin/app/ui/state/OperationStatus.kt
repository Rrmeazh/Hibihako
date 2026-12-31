package io.hibihako.app.ui.state

import androidx.annotation.StringRes
import io.hibihako.app.data.backup.PreparedBackup

internal enum class EditStatus { Idle, Working, Saved, Deleted, Failed }
internal enum class TagEditStatus { Idle, Working, Completed, Duplicate, Failed }

internal sealed interface BackupStatus {
    data object Idle : BackupStatus
    data object Exporting : BackupStatus
    data object Reading : BackupStatus
    data object Restoring : BackupStatus
    data class Ready(val backup: PreparedBackup) : BackupStatus
    data class Message(@StringRes val text: Int, val restored: Boolean = false) : BackupStatus
}
