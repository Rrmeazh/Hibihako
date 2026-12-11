package io.hibihako.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddAnniversaryDialog(
    today: LocalDate,
    tags: List<String>,
    saveStatus: SaveStatus,
    onSave: (String, LocalDate, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    var epochDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var choosingDate by rememberSaveable { mutableStateOf(false) }
    var choosingTag by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(epochDay)
    val untagged = stringResource(R.string.untagged)
    val all = stringResource(R.string.all_tags)
    val tagName = tag.trim()
    val invalidTag = tagName == all
    val editable = saveStatus == SaveStatus.Idle || saveStatus == SaveStatus.Failed

    AlertDialog(
        onDismissRequest = { if (editable) onDismiss() },
        title = { Text(stringResource(R.string.add_anniversary)) },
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
                            IconButton(onClick = { choosingTag = true }, enabled = editable) {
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
                if (saveStatus == SaveStatus.Failed) {
                    Text(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = editable && name.isNotBlank() && !invalidTag,
                onClick = {
                    val optionalTag = tagName.takeUnless { it.isEmpty() || it == untagged }
                    onSave(name.trim(), date, optionalTag)
                },
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = editable) {
                Text(stringResource(R.string.cancel))
            }
        },
    )

    if (choosingDate) {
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
                            epochDay = Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate().toEpochDay()
                            choosingDate = false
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
