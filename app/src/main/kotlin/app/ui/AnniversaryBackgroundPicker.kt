package io.hibihako.app.ui

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import io.hibihako.app.R
import io.hibihako.app.data.BackgroundImage

internal data class AnniversaryBackground(val color: Int? = null, val photo: BackgroundImage? = null) {
    val isCustom: Boolean get() = color != null || photo != null

    fun foreground(default: Color): Color = when {
        photo != null -> Color.White
        color != null -> if (Color(color).luminance() > 0.179f) Color.Black else Color.White
        else -> default
    }
}

@Composable
internal fun AnniversaryColorPicker(
    currentColor: Int?,
    onColor: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    ColorPickerDialog(
        title = R.string.solid_background,
        initialColor = currentColor ?: MaterialTheme.colorScheme.surface.toArgb(),
        onConfirm = onColor,
        onDismiss = onDismiss,
        extraControls = {
            HorizontalDivider()
            TextButton(onClick = { onColor(null) }) {
                Text(stringResource(R.string.background_from_theme))
            }
        },
    )
}
