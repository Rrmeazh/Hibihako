package io.hibihako.app.ui.screens.editor

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.hibihako.app.R
import io.hibihako.app.data.reminder.ReminderSettings
import io.hibihako.app.data.reminder.nextDate
import io.hibihako.app.platform.reminder.exactRemindersAllowed
import io.hibihako.app.platform.reminder.remindersAllowed
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.AppTextField
import io.hibihako.app.ui.components.controls.SettingsItem
import io.hibihako.app.ui.components.controls.SettingsToggle
import io.hibihako.app.ui.components.controls.verticalScrollWithScrollbar
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.text.dateFormatter
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun ReminderFields(
    settings: ReminderSettings,
    date: LocalDate?,
    lastSentDay: Long?,
    days: String,
    invalidDays: Boolean,
    editable: Boolean,
    onChange: (ReminderSettings) -> Unit,
    onDays: (String) -> Unit,
) {
    val context = LocalContext.current
    var choosingTime by rememberSaveable { mutableStateOf(false) }
    var allowed by remember { mutableStateOf(context.remindersAllowed()) }
    var exact by remember { mutableStateOf(context.exactRemindersAllowed()) }
    LifecycleResumeEffect(context) {
        allowed = context.remindersAllowed()
        exact = context.exactRemindersAllowed()
        onPauseOrDispose {}
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = context.remindersAllowed()
    }

    SettingsToggle(stringResource(R.string.event_reminder), settings.enabled, enabled = editable) { enabled ->
        onChange(settings.copy(enabled = enabled))
        if (enabled && !allowed && Build.VERSION.SDK_INT >= 33) {
            request.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    if (settings.enabled) {
        HorizontalDivider()
        SettingsToggle(stringResource(R.string.reminder_yearly), settings.yearly, enabled = editable) {
            onChange(settings.copy(yearly = it))
        }
        SettingsToggle(stringResource(R.string.reminder_milestones), settings.milestones, enabled = editable) {
            onChange(settings.copy(milestones = it))
        }
        SettingsToggle(stringResource(R.string.reminder_custom), settings.customEnabled, enabled = editable) {
            onChange(settings.copy(customEnabled = it))
        }
        if (settings.customEnabled) {
            AppTextField(
                value = days,
                onValueChange = onDays,
                modifier = Modifier.fillMaxWidth().padding(horizontal = spacingLarge),
                label = { AppText(stringResource(R.string.reminder_days)) },
                enabled = editable,
                isError = invalidDays,
                supportingText = {
                    AppText(stringResource(if (invalidDays) R.string.reminder_days_error else R.string.reminder_days_hint))
                },
            )
        }
        val time = LocalTime.of(settings.minuteOfDay / 60, settings.minuteOfDay % 60)
        SettingsItem(
            label = stringResource(R.string.reminder_time),
            selectedValue = time.format(DateTimeFormatter.ofPattern("HH:mm")),
            enabled = editable,
            onClick = { choosingTime = true },
        )
        Column(
            modifier = Modifier.padding(start = spacingLarge, end = spacingLarge, bottom = spacingLarge),
            verticalArrangement = Arrangement.spacedBy(spacingSmall),
        ) {
            if (!invalidDays && date != null) {
                val next = settings.nextDate(date, LocalDate.now(), lastSentDay)
                val label = when {
                    !settings.valid() -> stringResource(R.string.reminder_choose_rule)
                    next == null -> stringResource(R.string.reminder_expired)
                    else -> stringResource(R.string.reminder_next, next.format(dateFormatter()))
                }
                AppText(label, style = MaterialTheme.typography.bodySmall)
            }
            if (!allowed || !exact) ReminderAccess(allowed, editable)
        }
    }
    if (choosingTime) {
        ReminderTimePicker(settings.minuteOfDay, onDismiss = { choosingTime = false }) {
            onChange(settings.copy(minuteOfDay = it))
            choosingTime = false
        }
    }
}

@Composable
private fun ReminderAccess(allowed: Boolean, editable: Boolean) {
    val context = LocalContext.current
    AppText(
        stringResource(if (allowed) R.string.reminder_inexact else R.string.reminder_blocked),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
    AppTextButton(
        enabled = editable,
        onClick = {
            val packageUri = "package:${context.packageName}".toUri()
            val target = if (allowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
            } else {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            try {
                context.startActivity(target)
            } catch (_: ActivityNotFoundException) {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
            }
        },
    ) { AppText(stringResource(if (allowed) R.string.reminder_allow_exact else R.string.reminder_notifications)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePicker(minute: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val state = rememberTimePickerState(minute / 60, minute % 60, DateFormat.is24HourFormat(LocalContext.current))
    AppDialog(
        onDismissRequest = onDismiss,
        title = { AppText(stringResource(R.string.reminder_time)) },
        text = { Column(Modifier.verticalScrollWithScrollbar()) { TimePicker(state) } },
        confirmButton = {
            AppTextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                AppText(stringResource(R.string.confirm))
            }
        },
        dismissButton = { AppTextButton(onClick = onDismiss) { AppText(stringResource(R.string.cancel)) } },
    )
}
