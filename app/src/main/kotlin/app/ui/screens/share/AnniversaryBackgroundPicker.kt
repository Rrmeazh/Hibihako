package io.hibihako.app.ui.screens.share

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.ui.components.controls.AppText
import io.hibihako.app.ui.components.controls.SettingSegments
import io.hibihako.app.ui.components.pickers.ColorPickerDialog
import io.hibihako.app.ui.components.pickers.formatHexColor

@Composable
internal fun AnniversaryColorPicker(
    currentColor: Int?,
    onColor: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val themeColor = colors.primary.toArgb()
    ColorPickerDialog(
        title = R.string.solid_background,
        initialColor = currentColor ?: colors.surface.toArgb(),
        onConfirm = onColor,
        onDismiss = onDismiss,
        extraControls = {
            HorizontalDivider()
            SettingSegments(
                labels = listOf(R.string.background_from_theme, R.string.reset_background),
                selected = null,
                modifier = Modifier.fillMaxWidth(),
            ) { onColor(if (it == 0) themeColor else null) }
            AppText(
                stringResource(R.string.background_from_theme_hint, formatHexColor(themeColor)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        },
    )
}
