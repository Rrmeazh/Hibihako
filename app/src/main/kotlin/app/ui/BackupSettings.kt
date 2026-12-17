package io.hibihako.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val backupTimestampFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd-HH-mm-ss", Locale.ROOT)

@Composable
internal fun BackupSettings(
    status: BackupStatus,
    onExport: (Uri) -> Unit,
    onRead: (Uri) -> Unit,
    onRestore: () -> Unit,
    onCancelRestore: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val createDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(onExport) }
    val openDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onRead) }
    val progress = when (status) {
        BackupStatus.Exporting -> R.string.backup_exporting
        BackupStatus.Reading -> R.string.backup_reading
        BackupStatus.Restoring -> R.string.backup_restoring
        else -> null
    }

    SettingsSection(
        label = R.string.backup_and_restore,
        leadingIcon = painterResource(R.drawable.ic_settings_archive),
        expanded = expanded || progress != null,
        onToggle = { expanded = !expanded },
        toggleEnabled = status == BackupStatus.Idle,
    ) {
        val enabled = status == BackupStatus.Idle
        SettingsItem(
            label = stringResource(R.string.create_backup),
            enabled = enabled,
            onClick = {
                val timestamp = LocalDateTime.now().format(backupTimestampFormatter)
                createDocument.launch("Hibihako-$timestamp.json")
            },
        )
        SettingsItem(
            label = stringResource(R.string.restore_backup),
            enabled = enabled,
            onClick = { openDocument.launch(arrayOf("*/*")) },
        )
        if (progress != null) {
            Text(
                stringResource(progress),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (status is BackupStatus.Ready) {
        AlertDialog(
            onDismissRequest = onCancelRestore,
            title = { Text(stringResource(R.string.restore_backup)) },
            text = {
                Text(
                    stringResource(
                        R.string.confirm_restore_backup,
                        status.backup.anniversaries.size,
                        status.backup.tags.size,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onRestore) { Text(stringResource(R.string.restore)) }
            },
            dismissButton = {
                TextButton(onClick = onCancelRestore) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
