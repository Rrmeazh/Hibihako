package io.hibihako.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                val colors = MaterialTheme.colorScheme
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(CircleShape)) {
                    ColorSample(R.string.palette_primary, colors.primary, colors.onPrimary)
                    ColorSample(R.string.palette_primary_container, colors.primaryContainer, colors.onPrimaryContainer)
                    ColorSample(R.string.palette_secondary_container, colors.secondaryContainer, colors.onSecondaryContainer)
                }
                ExampleAnniversaryCard(today)
            }
            ColorPickerControls(picker)
            HorizontalDivider()
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = wallpaperAvailable,
                border = primaryButtonBorder(wallpaperAvailable),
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

@Composable
private fun RowScope.ColorSample(@StringRes label: Int, background: Color, foreground: Color) {
    val context = LocalContext.current
    val name = stringResource(label)
    val hex = formatHexColor(background.toArgb())
    val description = stringResource(R.string.palette_color_value, name, hex)
    val copyLabel = stringResource(R.string.copy_color_value)
    fun copyColor(): Boolean {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText(name, hex))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, R.string.color_value_copied, Toast.LENGTH_SHORT).show()
        }
        return true
    }

    Box(
        modifier = Modifier.weight(1f).fillMaxHeight().background(background)
            .semantics {
                contentDescription = description
                onLongClick(copyLabel, ::copyColor)
            }
            .pointerInput(hex, name) { detectTapGestures(onLongPress = { copyColor() }) }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = hex,
            style = MaterialTheme.typography.bodyMedium.copy(color = foreground),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 14.sp),
        )
    }
}
