package io.hibihako.app.ui.screens.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.preferences.FontPreset
import io.hibihako.app.data.storage.FontSelection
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
import io.hibihako.app.ui.text.userText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun FontPresetManagementScreen(
    presets: List<FontPreset>?,
    onSelect: (FontSelection) -> Unit,
    onRename: suspend (String, String) -> Unit,
    onDelete: suspend (String) -> Unit,
    onBack: () -> Unit,
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onBack)
    AppScaffold(topBar = { ContentTopBar(R.string.font_preset_management, onBack) }) { insets ->
        if (presets.isNullOrEmpty()) {
            Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) {
                val message = if (presets == null) R.string.font_presets_failed else R.string.no_font_presets
                AppText(stringResource(message), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                items(presets, key = { it.id }) { preset ->
                    val select = { onSelect(preset.selection) }
                    AppCard(modifier = Modifier.contentWidth(), onClick = select) {
                        Column(
                            modifier = Modifier.padding(
                                start = spacingLarge, end = spacingExtraSmall,
                                top = spacingExtraSmall, bottom = spacingMedium,
                            ),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppText(
                                    userText(preset.name),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                AppIconButton(onClick = select) {
                                    Icon(Icons.Default.Check, stringResource(R.string.select_font_preset))
                                }
                                AppIconButton(onClick = {
                                    deleting = false
                                    editingId = preset.id
                                }) {
                                    Icon(Icons.Default.Edit, stringResource(R.string.rename_font_preset))
                                }
                                AppIconButton(destructive = true, onClick = {
                                    deleting = true
                                    editingId = preset.id
                                }) {
                                    Icon(Icons.Default.Delete, stringResource(R.string.delete_font_preset))
                                }
                            }
                            AppText(
                                fontSummary(preset.selection),
                                modifier = Modifier.padding(end = spacingMedium),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    presets?.firstOrNull { it.id == editingId }?.let { preset ->
        FontPresetDialog(
            presets = presets,
            preset = preset,
            deleting = deleting,
            onDismiss = { editingId = null },
            onConfirm = { name ->
                if (deleting) onDelete(preset.id) else onRename(preset.id, name)
            },
        )
    }
}

@Composable
private fun fontSummary(selection: FontSelection): String {
    val primary = selection.primary?.name ?: stringResource(R.string.system_default)
    val fonts = selection.fallback?.let { stringResource(R.string.font_preset_pair, primary, it.name) } ?: primary
    return if (selection.bold) stringResource(R.string.font_preset_bold, fonts) else fonts
}

@Composable
internal fun FontPresetDialog(
    presets: List<FontPreset>?,
    preset: FontPreset? = null,
    deleting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: suspend (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(preset?.name.orEmpty()) }
    var working by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val normalized = name.trim()
    val title = when {
        deleting -> R.string.delete_font_preset
        preset != null -> R.string.rename_font_preset
        else -> R.string.save_font_preset
    }
    val duplicate = presets?.any { it.id != preset?.id && it.name == normalized } == true
    val error = when {
        presets == null -> R.string.font_presets_failed
        duplicate -> R.string.font_preset_duplicate
        failed -> R.string.font_preset_change_failed
        else -> null
    }
    AppDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { AppText(stringResource(title)) },
        text = {
            if (deleting) {
                Column(verticalArrangement = Arrangement.spacedBy(spacingSmall)) {
                    AppText(stringResource(R.string.confirm_delete_font_preset, userText(name)))
                    error?.let { AppText(stringResource(it), color = MaterialTheme.colorScheme.error) }
                }
            } else {
                AppTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        failed = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { AppText(stringResource(R.string.font_preset_name)) },
                    enabled = !working,
                    isError = error != null,
                    supportingText = error?.let { id -> { AppText(stringResource(id)) } },
                )
            }
        },
        confirmButton = {
            AppTextButton(
                enabled = !working && normalized.isNotEmpty() && presets != null && !duplicate,
                destructive = deleting,
                onClick = {
                    working = true
                    scope.launch {
                        try {
                            onConfirm(normalized)
                            onDismiss()
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            failed = true
                        } finally {
                            working = false
                        }
                    }
                },
            ) { AppText(stringResource(if (deleting) R.string.delete else R.string.save)) }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss, enabled = !working) { AppText(stringResource(R.string.cancel)) }
        },
    )
}
