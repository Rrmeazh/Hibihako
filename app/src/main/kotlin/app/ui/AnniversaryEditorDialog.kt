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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import java.time.LocalDate

@Composable
internal fun AnniversaryEditorDialog(
    record: AnniversaryCardData?,
    initialDate: LocalDate,
    tags: List<String>,
    editStatus: EditStatus,
    onSave: (String, LocalDate, String?) -> Unit,
    onDelete: (() -> Unit)?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(record?.name.orEmpty()) }
    var tag by rememberSaveable { mutableStateOf(record?.tag.orEmpty()) }
    val wheels = rememberDateWheelState(initialDate)
    var choosingTag by rememberSaveable { mutableStateOf(false) }
    var confirmingDeletion by rememberSaveable { mutableStateOf(false) }
    val untagged = stringResource(R.string.untagged)
    val all = stringResource(R.string.all_tags)
    val tagName = tag.takeIf { it == record?.tag || it in tags } ?: tag.trim()
    val invalidTag = tagName == all
    val editable = editStatus == EditStatus.Idle || editStatus == EditStatus.Failed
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
                Column(verticalArrangement = Arrangement.spacedBy(spacingSmall)) {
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

    val fields: @Composable () -> Unit = {
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        DateWheels(wheels, enabled = editable)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            textStyle = MaterialTheme.typography.bodyLarge,
            label = { Text(stringResource(R.string.anniversary_name)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = editable,
        )
        Box {
            OutlinedTextField(
                value = tag,
                onValueChange = { tag = it },
                textStyle = MaterialTheme.typography.bodyLarge,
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
    val actions: @Composable () -> Unit = {
        val selectedDate = wheels.selectedDate
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacingSmall),
        ) {
            val actionModifier = Modifier.weight(1f)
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
                enabled = editable && selectedDate != null && name.isNotBlank() && !invalidTag,
                onClick = {
                    val optionalTag = tagName.takeUnless { it.isEmpty() || it == untagged }
                    selectedDate?.let { onSave(name.trim(), it, optionalTag) }
                },
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }

    if (record == null) {
        HomeBottomSheet(R.string.add_anniversary, onDismiss, dismissEnabled = editable) {
            fields()
            actions()
        }
    } else {
        AlertDialog(
            onDismissRequest = { if (editable) onDismiss() },
            title = { Text(stringResource(R.string.edit_anniversary)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(spacingMedium),
                ) { fields() }
            },
            confirmButton = actions,
        )
    }
}
