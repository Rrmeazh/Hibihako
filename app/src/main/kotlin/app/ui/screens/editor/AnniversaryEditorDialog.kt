package io.hibihako.app.ui.screens.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppIconButton
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.AppTextField
import io.hibihako.app.ui.components.controls.HomeBottomSheet
import io.hibihako.app.ui.components.controls.verticalScrollWithScrollbar
import io.hibihako.app.ui.components.pickers.DateWheels
import io.hibihako.app.ui.components.pickers.rememberDateWheelState
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.state.AnniversaryCardData
import io.hibihako.app.ui.state.EditStatus
import io.hibihako.app.ui.text.tagLabel
import io.hibihako.app.ui.text.userText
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
    val tagName = tag.takeIf { it == record?.tag || it in tags } ?: tag.trim()
    val editable = editStatus == EditStatus.Idle || editStatus == EditStatus.Failed

    if (confirmingDeletion && record != null && onDelete != null) {
        val cancelDeletion = {
            confirmingDeletion = false
            onClearError()
        }
        AppDialog(
            onDismissRequest = { if (editable) cancelDeletion() },
            title = { AppText(stringResource(R.string.delete_anniversary)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacingSmall)) {
                    AppText(stringResource(R.string.confirm_delete_anniversary, userText(record.name)))
                    if (editStatus == EditStatus.Failed) {
                        AppText(stringResource(R.string.delete_failed), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                AppTextButton(onClick = onDelete, enabled = editable, destructive = true) {
                    AppText(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                AppTextButton(onClick = cancelDeletion, enabled = editable) {
                    AppText(stringResource(R.string.cancel))
                }
            },
        )
        return
    }

    val fields: @Composable () -> Unit = {
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        DateWheels(wheels, enabled = editable)
        AppTextField(
            value = name,
            onValueChange = { name = it },
            label = { AppText(stringResource(R.string.anniversary_name)) },
            modifier = Modifier.fillMaxWidth(),
            enabled = editable,
        )
        Box {
            AppTextField(
                value = tag,
                onValueChange = { tag = it },
                label = { AppText(stringResource(R.string.anniversary_tag)) },
                placeholder = { AppText(tagLabel(null)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = editable,
                trailingIcon = {
                    AppIconButton(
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
                (listOf(null) + tags).forEach { option ->
                    DropdownMenuItem(
                        text = { AppText(tagLabel(option, distinguishDuplicates = true)) },
                        onClick = {
                            tag = option.orEmpty()
                            choosingTag = false
                        },
                    )
                }
            }
        }
        if (editStatus == EditStatus.Failed) {
            AppText(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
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
                AppTextButton(
                    modifier = actionModifier,
                    onClick = {
                        onClearError()
                        confirmingDeletion = true
                    },
                    enabled = editable,
                    destructive = true,
                ) {
                    AppText(stringResource(R.string.delete))
                }
            }
            AppTextButton(modifier = actionModifier, onClick = onDismiss, enabled = editable) {
                AppText(stringResource(R.string.cancel))
            }
            AppTextButton(
                modifier = actionModifier,
                enabled = editable && selectedDate != null && name.isNotBlank(),
                onClick = {
                    val optionalTag = tagName.ifEmpty { null }
                    selectedDate?.let { onSave(name.trim(), it, optionalTag) }
                },
            ) {
                AppText(stringResource(R.string.save))
            }
        }
    }

    if (record == null) {
        HomeBottomSheet(R.string.add_anniversary, onDismiss, dismissEnabled = editable) {
            fields()
            actions()
        }
    } else {
        AppDialog(
            onDismissRequest = { if (editable) onDismiss() },
            title = { AppText(stringResource(R.string.edit_anniversary)) },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(inOuterPadding = true),
                    verticalArrangement = Arrangement.spacedBy(spacingMedium),
                ) { fields() }
            },
            confirmButton = actions,
        )
    }
}
