package io.hibihako.app.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppOutlinedButton
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.OptionLabel
import io.hibihako.app.ui.components.controls.SettingsSection
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.state.BackupStatus
import io.hibihako.app.ui.text.anniversaryCount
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
    val enabled = status == BackupStatus.Idle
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
        toggleEnabled = enabled,
        contentIndent = 0.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacingLarge),
            horizontalArrangement = Arrangement.spacedBy(spacingMedium),
        ) {
            val button = Modifier.weight(1f)
            AppOutlinedButton(
                modifier = button,
                enabled = enabled,
                onClick = {
                    val timestamp = LocalDateTime.now().format(backupTimestampFormatter)
                    createDocument.launch("Hibihako-$timestamp.json")
                },
            ) { OptionLabel(R.string.create_backup) }
            AppOutlinedButton(
                modifier = button,
                enabled = enabled,
                onClick = { openDocument.launch(arrayOf("*/*")) },
            ) { OptionLabel(R.string.restore_backup) }
        }
        if (progress != null) {
            AppText(
                stringResource(progress),
                modifier = Modifier.padding(horizontal = spacingLarge, vertical = spacingSmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (status is BackupStatus.Ready) {
        AppDialog(
            onDismissRequest = onCancelRestore,
            title = { AppText(stringResource(R.string.restore_backup)) },
            text = {
                val tags = status.backup.tags.size
                AppText(
                    stringResource(
                        R.string.confirm_restore_backup,
                        anniversaryCount(status.backup.anniversaries.size),
                        pluralStringResource(R.plurals.custom_tag_count, tags, tags),
                    ),
                )
            },
            confirmButton = {
                AppTextButton(onClick = onRestore) { AppText(stringResource(R.string.restore)) }
            },
            dismissButton = {
                AppTextButton(onClick = onCancelRestore) { AppText(stringResource(R.string.cancel)) }
            },
        )
    }
}
