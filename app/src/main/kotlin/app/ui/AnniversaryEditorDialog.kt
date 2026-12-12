package io.hibihako.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnniversaryEditorDialog(
    record: AnniversaryCardData?,
    today: LocalDate,
    tags: List<String>,
    editStatus: EditStatus,
    onSave: (String, LocalDate, String?) -> Unit,
    onDelete: (() -> Unit)?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(record?.name.orEmpty()) }
    var tag by rememberSaveable { mutableStateOf(record?.tag.orEmpty()) }
    var epochDay by rememberSaveable { mutableStateOf((record?.date ?: today).toEpochDay()) }
    var choosingDate by rememberSaveable { mutableStateOf(false) }
    var choosingTag by rememberSaveable { mutableStateOf(false) }
    var confirmingDeletion by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(epochDay)
    val untagged = stringResource(R.string.untagged)
    val all = stringResource(R.string.all_tags)
    val tagName = tag.takeIf { it == record?.tag || it in tags } ?: tag.trim()
    val invalidTag = tagName == all
    val editable = editStatus == EditStatus.Idle || editStatus == EditStatus.Failed
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val deleteColors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)

    if (confirmingDeletion && record != null && onDelete != null) {
        val cancelDeletion = {
            confirmingDeletion = false
            onClearError()
        }
        AlertDialog(
            onDismissRequest = { if (editable) cancelDeletion() },
            title = { Text(stringResource(R.string.delete_anniversary)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.confirm_delete_anniversary, record.name))
                    if (editStatus == EditStatus.Failed) {
                        Text(stringResource(R.string.delete_failed), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDelete, enabled = editable, colors = deleteColors) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = cancelDeletion, enabled = editable) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = { if (editable) onDismiss() },
        title = {
            Text(stringResource(if (record == null) R.string.add_anniversary else R.string.edit_anniversary))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.anniversary_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = editable,
                )
                OutlinedButton(
                    onClick = { choosingDate = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = editable,
                ) {
                    Text(date.format(anniversaryDateFormatter))
                }
                Box {
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { tag = it },
                        label = { Text(stringResource(R.string.anniversary_tag)) },
                        placeholder = { Text(untagged) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = editable,
                        isError = invalidTag,
                        supportingText = if (invalidTag) {
                            { Text(stringResource(R.string.reserved_tag)) }
                        } else {
                            null
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    choosingTag = true
                                },
                                enabled = editable,
                            ) {
                                Icon(Icons.Default.ArrowDropDown, stringResource(R.string.filter_tags))
                            }
                        },
                    )
                    DropdownMenu(expanded = choosingTag, onDismissRequest = { choosingTag = false }) {
                        (listOf(untagged) + tags).forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = {
                                tag = option
                                choosingTag = false
                            })
                        }
                    }
                }
                if (editStatus == EditStatus.Failed) {
                    Text(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Row(
                modifier = if (onDelete != null) Modifier.fillMaxWidth() else Modifier,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val actionModifier = if (onDelete != null) Modifier.weight(1f) else Modifier
                if (onDelete != null) {
                    TextButton(
                        modifier = actionModifier,
                        onClick = {
                            onClearError()
                            confirmingDeletion = true
                        },
                        enabled = editable,
                        colors = deleteColors,
                    ) {
                        Text(stringResource(R.string.delete))
                    }
                }
                TextButton(modifier = actionModifier, onClick = onDismiss, enabled = editable) {
                    Text(stringResource(R.string.cancel))
                }
                TextButton(
                    modifier = actionModifier,
                    enabled = editable && name.isNotBlank() && !invalidTag,
                    onClick = {
                        val optionalTag = tagName.takeUnless { it.isEmpty() || it == untagged }
                        onSave(name.trim(), date, optionalTag)
                    },
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        },
    )

    val selectDate: (LocalDate) -> Unit = {
        epochDay = it.toEpochDay()
        choosingDate = false
    }
    if (choosingDate && date.year !in DatePickerDefaults.YearRange) {
        AnniversaryDateInputDialog(
            date = date,
            onSelect = selectDate,
            onDismiss = { choosingDate = false },
        )
    } else if (choosingDate) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { choosingDate = false },
            confirmButton = {
                val selected = picker.selectedDateMillis
                TextButton(
                    enabled = selected != null,
                    onClick = {
                        selected?.let {
                            selectDate(Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate())
                        }
                    },
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { choosingDate = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(state = picker)
        }
    }
}

@Composable
private fun AnniversaryDateInputDialog(
    date: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by rememberSaveable { mutableStateOf(date.toString()) }
    val parsedDate = remember(input) {
        try {
            LocalDate.parse(input.trim())
        } catch (_: DateTimeParseException) {
            null
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_anniversary_date)) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(stringResource(R.string.anniversary_date_iso)) },
                isError = parsedDate == null,
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(enabled = parsedDate != null, onClick = { parsedDate?.let(onSelect) }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
