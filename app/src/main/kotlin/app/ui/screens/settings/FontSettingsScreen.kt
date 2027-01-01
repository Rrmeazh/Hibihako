package io.hibihako.app.ui.screens.settings

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hibihako.app.R
import io.hibihako.app.data.storage.AppFontStore
import io.hibihako.app.data.storage.AppFonts
import io.hibihako.app.data.storage.FontSelection
import io.hibihako.app.ui.components.anniversary.ExampleAnniversaryCard
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppOutlinedButton
import io.hibihako.app.ui.components.controls.OptionLabel
import io.hibihako.app.ui.components.controls.SettingsItem
import io.hibihako.app.ui.components.controls.SettingsToggle
import io.hibihako.app.ui.layout.spacingMedium
import io.hibihako.app.ui.theme.AppFontTheme
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun FontSettingsScreen(
    saved: AppFonts,
    store: AppFontStore,
    today: LocalDate,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val supportsFallback = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    var draft by rememberSaveable { mutableStateOf(saved.selection) }
    var preview by remember { mutableStateOf(saved) }
    var pickingFallback by rememberSaveable { mutableStateOf(false) }
    val presets by store.presets.collectAsStateWithLifecycle(initialValue = emptyList())
    var managing by rememberSaveable { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    val busy = working || preview.selection != draft

    fun cancel() {
        if (busy) return
        working = true
        scope.launch {
            store.discard(draft)
            onBack()
        }
    }

    fun reportInvalidFont() {
        Toast.makeText(context, R.string.font_invalid, Toast.LENGTH_LONG).show()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        working = true
        scope.launch {
            try {
                val font = store.importFont(uri)
                draft = if (pickingFallback) draft.copy(fallback = font) else draft.copy(primary = font)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                reportInvalidFont()
            } finally {
                working = false
            }
        }
    }
    LaunchedEffect(draft) {
        if (draft == preview.selection) return@LaunchedEffect
        if (draft.files == preview.selection.files) {
            preview = preview.copy(selection = draft)
            return@LaunchedEffect
        }
        try {
            val next = store.load(draft)
            store.discard(preview.selection, draft)
            preview = next
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            store.discard(draft, preview.selection)
            draft = preview.selection
            reportInvalidFont()
        }
    }

    if (managing) {
        FontPresetManagementScreen(
            presets = presets,
            onSelect = {
                draft = it
                managing = false
            },
            onRename = store::renamePreset,
            onDelete = { store.deletePreset(it, draft) },
            onBack = { managing = false },
        )
        return
    }

    if (naming) {
        FontPresetDialog(
            presets = presets,
            onDismiss = { naming = false },
            onConfirm = { store.savePreset(it, draft) },
        )
    }

    AppearanceEditor(
        title = R.string.app_fonts,
        hint = if (supportsFallback) R.string.font_hint else R.string.font_hint_legacy,
        busy = busy,
        canSave = draft != saved.selection,
        canReset = draft != FontSelection(),
        resetLabel = R.string.reset_fonts,
        onReset = { draft = FontSelection() },
        onCancel = ::cancel,
        onSave = { store.save(draft) },
        onBack = onBack,
    ) { enabled ->
        AppFontTheme(preview.typeface) { ExampleAnniversaryCard(today) }
        AppCard(Modifier.fillMaxWidth()) {
            Column {
                fun chooseFont(fallback: Boolean) {
                    pickingFallback = fallback
                    // Some document providers report fonts as application/octet-stream.
                    picker.launch(arrayOf("*/*"))
                }
                SettingsItem(
                    label = stringResource(R.string.primary_font),
                    selectedValue = draft.primary?.name ?: stringResource(R.string.system_default),
                    enabled = enabled,
                    onClick = { chooseFont(false) },
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) }
                HorizontalDivider()
                SettingsItem(
                    label = stringResource(R.string.fallback_font),
                    selectedValue = draft.fallback?.name ?: stringResource(R.string.system_default),
                    enabled = enabled && supportsFallback && draft.primary != null,
                    onClick = { chooseFont(true) },
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) }
                HorizontalDivider()
                SettingsToggle(
                    label = stringResource(R.string.bold_font),
                    checked = draft.bold,
                    enabled = enabled,
                    onChange = { draft = draft.copy(bold = it) },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacingMedium)) {
            AppOutlinedButton(
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = { naming = true },
            ) { OptionLabel(R.string.save_font_preset) }
            AppOutlinedButton(
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = { managing = true },
            ) { OptionLabel(R.string.use_font_presets) }
        }
    }
}
