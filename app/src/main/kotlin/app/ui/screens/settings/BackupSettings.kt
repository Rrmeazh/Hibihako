package io.hibihako.app.ui.screens.settings

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.data.backup.BackupSection
import io.hibihako.app.data.backup.BackupSummary
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppOutlinedButton
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.OptionLabel
import io.hibihako.app.ui.components.controls.SettingsSection
import io.hibihako.app.ui.components.controls.verticalScrollWithScrollbar
import io.hibihako.app.ui.layout.controlHeight
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.state.BackupStatus
import io.hibihako.app.ui.text.anniversaryCount
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException

private val backupTimestampFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd-HH-mm-ss", Locale.ROOT)

@Composable
internal fun BackupSettings(
    status: BackupStatus,
    exportSummary: BackupSummary,
    estimate: suspend (Set<BackupSection>) -> Long,
    onExport: (Uri, Set<BackupSection>) -> Unit,
    onRead: (Uri) -> Unit,
    onRestore: (Set<BackupSection>) -> Unit,
    onCancelRestore: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var exportSections by rememberSaveable { mutableStateOf(exportSummary.sections) }
    val createDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> if (uri != null) onExport(uri, exportSections) }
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
                    exportSections = exportSummary.sections
                    choosing = true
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

    if (choosing) {
        var size by remember(exportSections) { mutableStateOf<Long?>(null) }
        var failed by remember(exportSections) { mutableStateOf(false) }
        LaunchedEffect(exportSections) {
            val selection = exportSections
            try {
                size = if (selection.isEmpty()) 0L else estimate(selection)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed = true
            }
        }
        val bytes = size
        BackupDialog(
            restoring = false,
            summary = exportSummary,
            selected = exportSections,
            description = when {
                failed -> stringResource(R.string.backup_estimate_failed)
                bytes == null -> stringResource(R.string.backup_estimating)
                else -> stringResource(R.string.backup_estimate, Formatter.formatShortFileSize(LocalContext.current, bytes))
            },
            onChange = { exportSections = it },
            onConfirm = {
                choosing = false
                val timestamp = LocalDateTime.now().format(backupTimestampFormatter)
                createDocument.launch("Hibihako-$timestamp.zip")
            },
            onCancel = { choosing = false },
        )
    }
    if (status is BackupStatus.Ready) {
        val summary = status.backup.summary
        var selected by rememberSaveable(summary) { mutableStateOf(summary.sections) }
        BackupDialog(
            restoring = true,
            summary = summary,
            selected = selected,
            description = stringResource(R.string.confirm_restore_backup),
            onChange = { selected = it },
            onConfirm = { onRestore(selected) },
            onCancel = onCancelRestore,
        )
    }
}

@Composable
private fun BackupDialog(
    restoring: Boolean,
    summary: BackupSummary,
    selected: Set<BackupSection>,
    description: String,
    onChange: (Set<BackupSection>) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val title = if (restoring) R.string.restore_backup else R.string.create_backup
    AppDialog(
        onDismissRequest = onCancel,
        title = { AppText(stringResource(title)) },
        text = {
            Column(Modifier.verticalScrollWithScrollbar(inOuterPadding = true)) {
                for (section in BackupSection.entries) {
                    if (section !in summary.sections) continue
                    val checked = section in selected
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = controlHeight)
                            .toggleable(checked, role = Role.Checkbox) {
                                onChange(if (it) selected + section else selected - section)
                            }.padding(vertical = spacingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacingMedium),
                    ) {
                        Checkbox(checked, onCheckedChange = null)
                        Column {
                            val label = when (section) {
                                BackupSection.Events -> R.string.backup_events
                                BackupSection.Settings -> R.string.backup_settings
                                BackupSection.Icon -> R.string.app_icon
                                BackupSection.Fonts -> R.string.backup_fonts
                            }
                            AppText(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                            AppText(summary.detail(section), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                AppText(
                    description,
                    modifier = Modifier.padding(top = spacingMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            AppTextButton(onClick = onConfirm, enabled = selected.isNotEmpty()) {
                AppText(stringResource(if (restoring) R.string.restore else R.string.backup_create))
            }
        },
        dismissButton = {
            AppTextButton(onClick = onCancel) { AppText(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun BackupSummary.detail(section: BackupSection): String = when (section) {
    BackupSection.Events -> stringResource(
        R.string.backup_counts,
        anniversaryCount(events),
        pluralStringResource(R.plurals.custom_tag_count, tags, tags),
    )
    BackupSection.Settings -> stringResource(R.string.backup_settings_detail)
    BackupSection.Icon -> stringResource(if (customIcon) R.string.backup_custom_icon else R.string.backup_default_icon)
    BackupSection.Fonts -> if (presets == null) stringResource(R.string.font_presets_failed) else stringResource(
        R.string.backup_counts,
        pluralStringResource(R.plurals.backup_font_count, fontFiles, fontFiles),
        pluralStringResource(R.plurals.backup_preset_count, presets, presets),
    )
}
