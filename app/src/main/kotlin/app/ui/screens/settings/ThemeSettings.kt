package io.hibihako.app.ui.screens.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.preferences.Appearance
import io.hibihako.app.data.preferences.ThemeColorSource
import io.hibihako.app.data.preferences.ThemeMode
import io.hibihako.app.ui.components.controls.AppIcon
import io.hibihako.app.ui.components.controls.SettingsItem
import io.hibihako.app.ui.components.controls.SettingsSection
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
    onModeChange: (ThemeMode) -> Unit,
) {
    SettingsSection(
        label = R.string.appearance_settings,
        leadingIcon = painterResource(R.drawable.ic_settings_palette),
        expanded = expanded,
        onToggle = onToggle,
    ) {
        SettingChoice(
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
        SettingsItem(stringResource(R.string.app_icon), onClick = onAppIcon) {
            AppIcon(Modifier.size(appIconSize))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

private val ThemeMode.label: Int
    @StringRes get() = when (this) {
        ThemeMode.System -> R.string.follow_system
        ThemeMode.Light -> R.string.light_mode
        ThemeMode.Dark -> R.string.dark_mode_on
    }
