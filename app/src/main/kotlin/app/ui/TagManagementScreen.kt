package io.hibihako.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.TagEntity

@Composable
internal fun TagManagementScreen(
    tags: List<TagEntity>,
    records: List<AnniversaryCardData>,
    status: TagEditStatus,
    onSave: (Long?, String) -> Unit,
    onDelete: (Long) -> Unit,
    onClearStatus: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tagCounts = remember(records) { records.groupingBy { it.tag }.eachCount() }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editable = status != TagEditStatus.Working
    val deleteColors = ButtonDefaults.textButtonColors(contentColor = colors.error)

    LaunchedEffect(status) {
        if (status == TagEditStatus.Completed) {
            showEditor = false
            deletingId = null
            onClearStatus()
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            ContentTopBar(R.string.tag_management, onBack, backEnabled = editable) {
                IconButton(
                    enabled = editable,
                    onClick = {
                        editingId = null
                        name = ""
                        onClearStatus()
                        showEditor = true
                    },
                ) {
                    Icon(Icons.Default.Add, stringResource(R.string.add_tag))
                }
            }
        },
    ) { insets ->
        if (tags.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_custom_tags), color = colors.onSurfaceVariant)
            }
        } else {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(insets).verticalScrollbar(listState),
                contentPadding = PaddingValues(horizontal = contentHorizontalPadding, vertical = spacingLarge),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacingMedium),
            ) {
                items(tags, key = { it.id }) { tag ->
                    Surface(
                        modifier = Modifier.contentWidth(),
                        shape = MaterialTheme.shapes.large,
                        border = cardBorder(),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                start = spacingLarge, end = spacingExtraSmall,
                                top = spacingSmall, bottom = spacingSmall,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(spacingExtraSmall),
                            ) {
                                Text(tag.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    stringResource(R.string.tag_anniversary_count, tagCounts[tag.name] ?: 0),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                enabled = editable,
                                onClick = {
                                    editingId = tag.id
                                    name = tag.name
                                    onClearStatus()
                                    showEditor = true
                                },
                            ) {
                                Icon(Icons.Default.Edit, stringResource(R.string.rename_tag))
                            }
                            IconButton(
                                enabled = editable,
                                colors = IconButtonDefaults.iconButtonColors(contentColor = colors.error),
                                onClick = {
                                    onClearStatus()
                                    deletingId = tag.id
                                },
                            ) {
                                Icon(Icons.Default.Delete, stringResource(R.string.delete_tag))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val normalized = name.trim()
        val reserved = normalized == stringResource(R.string.all_tags) ||
            normalized == stringResource(R.string.untagged)
        val error = when {
            reserved -> R.string.tag_name_reserved
            status == TagEditStatus.Duplicate -> R.string.tag_name_duplicate
            status == TagEditStatus.Failed -> R.string.tag_change_failed
            else -> null
        }
        val closeEditor = {
            showEditor = false
            onClearStatus()
        }
        AlertDialog(
            onDismissRequest = { if (editable) closeEditor() },
            title = { Text(stringResource(if (editingId == null) R.string.add_tag else R.string.rename_tag)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (status == TagEditStatus.Duplicate || status == TagEditStatus.Failed) onClearStatus()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    label = { Text(stringResource(R.string.tag_name)) },
                    enabled = editable,
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { id -> { Text(stringResource(id)) } },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = editable && normalized.isNotEmpty() && !reserved && status != TagEditStatus.Duplicate,
                    onClick = { onSave(editingId, normalized) },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = closeEditor, enabled = editable) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    tags.firstOrNull { it.id == deletingId }?.let { tag ->
        val closeConfirmation = {
            deletingId = null
            onClearStatus()
        }
        AlertDialog(
            onDismissRequest = { if (editable) closeConfirmation() },
            title = { Text(stringResource(R.string.delete_tag)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacingSmall)) {
                    Text(stringResource(R.string.confirm_delete_tag, tag.name))
                    if (status == TagEditStatus.Failed) {
                        Text(stringResource(R.string.tag_change_failed), color = colors.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onDelete(tag.id) },
                    enabled = editable,
                    colors = deleteColors,
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = closeConfirmation, enabled = editable) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
