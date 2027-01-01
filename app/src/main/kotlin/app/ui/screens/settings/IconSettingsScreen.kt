package io.hibihako.app.ui.screens.settings

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.storage.BackgroundPhoto
import io.hibihako.app.data.storage.SquarePhotoCrop
import io.hibihako.app.platform.shortcut.AppShortcut
import io.hibihako.app.ui.components.controls.AppCard
import io.hibihako.app.ui.components.controls.AppIcon
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.LocalAppIcon
import io.hibihako.app.ui.components.controls.SettingControlRow
import io.hibihako.app.ui.components.controls.SettingTextField
import io.hibihako.app.ui.components.controls.SettingsItem
import io.hibihako.app.ui.components.controls.SettingsToggle
import io.hibihako.app.ui.components.controls.rememberShortcutState
import io.hibihako.app.ui.components.pickers.BackgroundCropDialog
import io.hibihako.app.ui.components.pickers.squarePhotoCropSaver
import io.hibihako.app.ui.layout.appIconBitmapSizePx
import io.hibihako.app.ui.layout.appIconSize
import io.hibihako.app.ui.layout.shortcutNameWidthFraction
import io.hibihako.app.ui.layout.spacingLarge
import kotlinx.coroutines.CancellationException

@Composable
internal fun IconSettingsScreen(onSave: suspend (Bitmap?) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val saved = LocalAppIcon.current
    val status = rememberShortcutState()
    val pinnedName = status.name
    val defaultName = stringResource(R.string.app_name)
    var name by rememberSaveable(pinnedName) { mutableStateOf(pinnedName ?: defaultName) }
    var sync by rememberSaveable(pinnedName) { mutableStateOf(pinnedName != null) }
    var reset by rememberSaveable { mutableStateOf(false) }
    var cropUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var selected by rememberSaveable { mutableStateOf<Uri?>(null) }
    var crop by rememberSaveable(stateSaver = squarePhotoCropSaver) { mutableStateOf(SquarePhotoCrop()) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { cropUri = it }

    // Rebuild a pending preview after recreation without putting a bitmap in saved state.
    LaunchedEffect(selected) {
        val uri = selected ?: return@LaunchedEffect
        if (preview != null) return@LaunchedEffect
        try {
            val photo = BackgroundPhoto.load(context, uri)
            preview = BackgroundPhoto.crop(photo.bitmap, crop).iconSize()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            selected = null
            Toast.makeText(context, R.string.icon_load_failed, Toast.LENGTH_SHORT).show()
        }
    }

    val icon = if (reset) null else preview ?: saved
    val changed = icon != saved
    val restoreShortcut = reset && pinnedName != null
    val syncShortcut = restoreShortcut || (sync && status.supported)
    val label = if (reset && pinnedName != null) pinnedName else name.trim()
    AppearanceEditor(
        title = R.string.app_icon,
        hint = R.string.app_icon_hint,
        resetLabel = R.string.reset_app_icon,
        canReset = icon != null,
        canSave = (changed || syncShortcut) && (!syncShortcut || label.isNotEmpty()),
        busy = selected != null && preview == null,
        onReset = {
            reset = true
            selected = null
            preview = null
            sync = false
            name = pinnedName ?: defaultName
        },
        onSave = {
            if (changed) onSave(icon)
            if (syncShortcut) {
                val success = AppShortcut(context).save(
                    bitmap = icon,
                    name = label,
                    previousName = pinnedName,
                    iconChanged = changed,
                )
                if (!success) Toast.makeText(context, R.string.shortcut_failed, Toast.LENGTH_LONG).show()
            }
        },
        onBack = onBack,
    ) { enabled ->
        AppIcon(Modifier.size(appIconSize * 4), custom = icon)
        AppCard(Modifier.fillMaxWidth()) {
            Column {
                SettingsItem(
                    label = stringResource(R.string.use_photo_background),
                    enabled = enabled,
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) }
                HorizontalDivider()
                val action = when {
                    pinnedName != null -> R.string.update_shortcut
                    status.supported -> R.string.create_shortcut
                    else -> R.string.shortcut_unavailable
                }
                SettingsToggle(
                    label = stringResource(action),
                    checked = syncShortcut,
                    enabled = enabled && status.supported && !restoreShortcut,
                    onChange = { sync = it },
                )
                if (syncShortcut) {
                    HorizontalDivider()
                    val title = stringResource(R.string.shortcut_name)
                    val nameEnabled = enabled && !restoreShortcut
                    SettingControlRow(title, nameEnabled) {
                        SettingTextField(
                            value = if (restoreShortcut) label else name,
                            onValueChange = { name = it },
                            modifier = Modifier.fillMaxWidth(shortcutNameWidthFraction),
                            label = title,
                            enabled = nameEnabled,
                        )
                    }
                    if (restoreShortcut) {
                        AppText(
                            stringResource(R.string.shortcut_reset_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = spacingLarge).padding(bottom = spacingLarge),
                        )
                    }
                }
            }
        }
    }

    cropUri?.let { uri ->
        BackgroundCropDialog(
            uri = uri,
            onCrop = { image ->
                preview = image.preview.iconSize()
                selected = uri
                crop = image.selection ?: SquarePhotoCrop()
                reset = false
                cropUri = null
            },
            onDismiss = { cropUri = null },
        )
    }
}

private fun Bitmap.iconSize() = Bitmap.createScaledBitmap(this, appIconBitmapSizePx, appIconBitmapSizePx, true)
