package io.hibihako.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.data.TagEntity

@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                title = { Text(stringResource(R.string.tag_management)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = editable) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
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
                },
            )
        },
    ) { insets ->
        if (tags.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_custom_tags), color = colors.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(insets),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(tags, key = { it.id }) { tag ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
