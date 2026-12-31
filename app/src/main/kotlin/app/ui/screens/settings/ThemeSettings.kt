package io.hibihako.app.ui.screens.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import io.hibihako.app.R
import io.hibihako.app.data.preferences.Appearance
import io.hibihako.app.data.preferences.ArrowDirection
import io.hibihako.app.data.preferences.ThemeColorSource
import io.hibihako.app.data.preferences.ThemeMode
import io.hibihako.app.ui.components.controls.AppDialog
import io.hibihako.app.ui.components.controls.AppIcon
import io.hibihako.app.ui.components.controls.AppTextButton
import io.hibihako.app.ui.components.controls.AppTextField
import io.hibihako.app.ui.components.controls.SettingsItem
import io.hibihako.app.ui.components.controls.SettingsSection
import io.hibihako.app.ui.components.controls.SettingsToggle
import io.hibihako.app.ui.components.pickers.formatHexColor
import io.hibihako.app.ui.layout.appIconSize

@Composable
internal fun ThemeSettings(
    appearance: Appearance,
    expanded: Boolean,
    onToggle: () -> Unit,
    onThemeColor: () -> Unit,
    fontName: String?,
    onFonts: () -> Unit,
    onAppIcon: () -> Unit,
    onHomeTitleChange: (String) -> Unit,
    onFutureArrowChange: (ArrowDirection) -> Unit,
    onModeChange: (ThemeMode) -> Unit,
) {
    SettingsSection(
        label = R.string.appearance_settings,
        leadingIcon = painterResource(R.drawable.ic_settings_palette),
        expanded = expanded,
        onToggle = onToggle,
    ) {
        AppearanceChoice(
            title = R.string.dark_mode,
            options = ThemeMode.entries,
            selected = appearance.mode,
            label = { stringResource(it.label) },
            onChange = onModeChange,
        )
        val wallpaper = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && appearance.colorSource == ThemeColorSource.Wallpaper
        SettingsItem(
            label = stringResource(R.string.theme_color),
            onClick = onThemeColor,
            selectedValue = if (wallpaper) {
                stringResource(R.string.theme_color_wallpaper)
            } else {
                formatHexColor(appearance.customColor)
            },
            swatch = if (wallpaper) MaterialTheme.colorScheme.primary else Color(appearance.customColor),
        ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        SettingsItem(
            label = stringResource(R.string.app_fonts),
            onClick = onFonts,
            selectedValue = fontName ?: stringResource(R.string.system_default),
        ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        HomeTitleSetting(appearance.homeTitle, onHomeTitleChange)
        SettingsItem(stringResource(R.string.app_icon), onClick = onAppIcon) {
            AppIcon(Modifier.size(appIconSize))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
        SettingsToggle(
            label = stringResource(R.string.arrow_direction),
            checked = appearance.futureArrow == ArrowDirection.Left,
            enabled = true,
        ) { reversed ->
            onFutureArrowChange(if (reversed) ArrowDirection.Left else ArrowDirection.Right)
        }
    }
}

@Composable
private fun HomeTitleSetting(title: String?, onSave: (String) -> Unit) {
    val label = stringResource(R.string.home_title_setting)
    val default = stringResource(R.string.home_title)
    val current = title ?: default
    var editing by rememberSaveable { mutableStateOf(false) }
    SettingsItem(label, onClick = { editing = true }, selectedValue = current) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
    if (!editing) return
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(current, selection = TextRange(current.length)))
    }
    val focus = remember { FocusRequester() }
    AppDialog(
        onDismissRequest = { editing = false },
        title = { Text(label) },
        text = {
            AppTextField(
                value = name,
                onValueChange = { name = it.copy(text = it.text.replace('\n', ' ').replace('\r', ' ')) },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                placeholder = { Text(default) },
                supportingText = { Text(stringResource(R.string.home_title_hint, default)) },
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        },
        confirmButton = {
            AppTextButton(onClick = {
                if (name.text != current) onSave(name.text)
                editing = false
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            AppTextButton(onClick = { editing = false }) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun <T> AppearanceChoice(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onChange: (T) -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    SettingsItem(
        label = stringResource(title),
        selectedValue = label(selected),
        onClick = { choosing = true },
    ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
    if (choosing) {
        SettingsChoices(
            title = title,
            options = options,
            selected = selected,
            label = label,
            onSelect = {
                choosing = false
                if (it != selected) onChange(it)
            },
            onDismiss = { choosing = false },
        )
    }
}

private val ThemeMode.label: Int
    @StringRes get() = when (this) {
        ThemeMode.System -> R.string.follow_system
        ThemeMode.Light -> R.string.light_mode
        ThemeMode.Dark -> R.string.dark_mode_on
    }
