package io.hibihako.app.ui

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hibihako.app.R
import io.hibihako.app.data.Appearance
import io.hibihako.app.data.ThemeColorSource
import java.time.LocalDate

@Composable
internal fun ThemeColorScreen(
    appearance: Appearance,
    today: LocalDate,
    onColorChange: (Int) -> Unit,
    onWallpaperColor: () -> Unit,
    onBack: () -> Unit,
) {
    val picker = rememberColorPicker(appearance.customColor)
    val wallpaperAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    SettingsLayout(
        title = R.string.theme_color,
        onBack = onBack,
        bottomBar = {
            AppearanceActions(enabled = true, canSave = picker.color != null, onCancel = onBack) {
                picker.color?.let {
                    onColorChange(it)
                    onBack()
                }
            }
        },
    ) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val draft = appearance.copy(colorSource = ThemeColorSource.Custom, customColor = picker.shownColor)
            HibihakoTheme(draft, useDarkTheme(appearance.mode)) {
                ExampleAnniversaryCard(today)
            }
            ColorPickerControls(picker)
            HorizontalDivider()
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = wallpaperAvailable,
                onClick = {
                    onWallpaperColor()
                    onBack()
                },
            ) {
                val label = if (wallpaperAvailable) R.string.theme_color_wallpaper else R.string.theme_color_wallpaper_unavailable
                Text(stringResource(label))
            }
        }
    }
}
