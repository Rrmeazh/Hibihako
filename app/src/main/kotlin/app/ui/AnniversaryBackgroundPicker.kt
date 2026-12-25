package io.hibihako.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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

@OptIn(ExperimentalMaterial3Api::class)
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
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val actions = listOf(
                    R.string.background_from_theme to themeColor,
                    R.string.reset_background to null,
                )
                actions.forEachIndexed { index, (label, color) ->
                    SegmentedButton(
                        selected = false,
                        onClick = { onColor(color) },
                        shape = SegmentedButtonDefaults.itemShape(index, actions.size),
                        colors = selectionSegmentColors(),
                        icon = {},
                    ) { OptionLabel(label) }
                }
            }
            Text(
                stringResource(R.string.background_from_theme_hint, formatHexColor(themeColor)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        },
    )
}
