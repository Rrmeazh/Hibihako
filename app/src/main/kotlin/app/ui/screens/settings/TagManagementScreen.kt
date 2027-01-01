package io.hibihako.app.ui.screens.settings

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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.database.TagEntity
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppIconButton
import io.hibihako.app.ui.components.controls.AppScaffold
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.AppTextField
import io.hibihako.app.ui.components.controls.ContentTopBar
import io.hibihako.app.ui.components.controls.verticalScrollbar
import io.hibihako.app.ui.layout.contentHorizontalPadding
import io.hibihako.app.ui.layout.contentWidth
import io.hibihako.app.ui.layout.spacingExtraSmall
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.layout.spacingSmall
import io.hibihako.app.ui.state.AnniversaryCardData
import io.hibihako.app.ui.state.TagEditStatus
import io.hibihako.app.ui.text.anniversaryCount
import io.hibihako.app.ui.text.tagLabel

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
    val tagCounts = remember(records) { records.groupingBy { it.tagId }.eachCount() }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editable = status != TagEditStatus.Working

    LaunchedEffect(status) {
        if (status == TagEditStatus.Completed) {
            showEditor = false
            deletingId = null
            onClearStatus()
        }
    }

    AppScaffold(
        topBar = {
            ContentTopBar(R.string.tag_management, onBack, backEnabled = editable) {
                AppIconButton(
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
                AppText(stringResource(R.string.no_custom_tags), color = colors.onSurfaceVariant)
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
                    AppCard(modifier = Modifier.contentWidth()) {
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
                                AppText(
                                    tagLabel(tag.name, distinguishDuplicates = true),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                AppText(
                                    anniversaryCount(tagCounts[tag.id] ?: 0),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            AppIconButton(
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
                            AppIconButton(
                                enabled = editable,
                                destructive = true,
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
        val error = when (status) {
            TagEditStatus.Duplicate -> R.string.tag_name_duplicate
            TagEditStatus.Failed -> R.string.tag_change_failed
            else -> null
        }
        val closeEditor = {
            showEditor = false
            onClearStatus()
        }
        AppDialog(
            onDismissRequest = { if (editable) closeEditor() },
            title = { AppText(stringResource(if (editingId == null) R.string.add_tag else R.string.rename_tag)) },
            text = {
                AppTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (status == TagEditStatus.Duplicate || status == TagEditStatus.Failed) onClearStatus()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { AppText(stringResource(R.string.tag_name)) },
                    enabled = editable,
                    isError = error != null,
                    supportingText = error?.let { id -> { AppText(stringResource(id)) } },
                )
            },
            confirmButton = {
                AppTextButton(
                    enabled = editable && normalized.isNotEmpty() && status != TagEditStatus.Duplicate,
                    onClick = { onSave(editingId, normalized) },
                ) { AppText(stringResource(R.string.save)) }
            },
            dismissButton = {
                AppTextButton(onClick = closeEditor, enabled = editable) { AppText(stringResource(R.string.cancel)) }
            },
        )
    }

    tags.firstOrNull { it.id == deletingId }?.let { tag ->
        val closeConfirmation = {
            deletingId = null
            onClearStatus()
        }
        AppDialog(
            onDismissRequest = { if (editable) closeConfirmation() },
            title = { AppText(stringResource(R.string.delete_tag)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacingSmall)) {
                    val label = tagLabel(tag.name, distinguishDuplicates = true)
                    AppText(stringResource(R.string.confirm_delete_tag, label, tagLabel(null)))
                    if (status == TagEditStatus.Failed) {
                        AppText(stringResource(R.string.tag_change_failed), color = colors.error)
                    }
                }
            },
            confirmButton = {
                AppTextButton(
                    onClick = { onDelete(tag.id) },
                    enabled = editable,
                    destructive = true,
                ) { AppText(stringResource(R.string.delete)) }
            },
            dismissButton = {
                AppTextButton(onClick = closeConfirmation, enabled = editable) {
                    AppText(stringResource(R.string.cancel))
                }
            },
        )
    }
}
