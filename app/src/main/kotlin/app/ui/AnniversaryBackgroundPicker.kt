package io.hibihako.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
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
internal fun AnniversaryBackgroundPicker(
    currentColor: Int?,
    onColor: (Int?) -> Unit,
    onPhoto: () -> Unit,
    onDismiss: () -> Unit,
) {
    var choosingColor by rememberSaveable { mutableStateOf(false) }
    if (choosingColor) {
        AnniversaryColorPicker(currentColor, onColor, onDismiss)
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.change_background)) },
            text = {
                Column {
                    BackgroundChoice(stringResource(R.string.solid_background), photo = false) {
                        choosingColor = true
                    }
                    BackgroundChoice(stringResource(R.string.photo_background), photo = true, onClick = onPhoto)
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            },
        )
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

@Composable
private fun BackgroundChoice(text: String, photo: Boolean, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Canvas(Modifier.size(24.dp)) {
            val strokeWidth = 1.8.dp.toPx()
            val left = size.width * 0.12f
            val top = size.height * 0.16f
            val width = size.width * 0.76f
            val height = size.height * 0.68f
            val radius = CornerRadius(size.width * 0.1f)
            if (photo) {
                drawRoundRect(color, Offset(left, top), Size(width, height), radius, style = Stroke(strokeWidth))
                drawCircle(color, size.width * 0.085f, Offset(size.width * 0.66f, size.height * 0.36f))
                drawPath(
                    Path().apply {
                        moveTo(size.width * 0.18f, size.height * 0.70f)
                        lineTo(size.width * 0.41f, size.height * 0.46f)
                        lineTo(size.width * 0.61f, size.height * 0.66f)
                        lineTo(size.width * 0.73f, size.height * 0.54f)
                        lineTo(size.width * 0.83f, size.height * 0.66f)
                    },
                    color,
                    style = Stroke(strokeWidth),
                )
            } else {
                drawRoundRect(color, Offset(left, top), Size(width, height), radius)
            }
        }
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
