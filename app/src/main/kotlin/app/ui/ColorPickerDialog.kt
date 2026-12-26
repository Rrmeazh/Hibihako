package io.hibihako.app.ui

import android.graphics.Color as AndroidColor
import android.view.inputmethod.InputMethodManager
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import io.hibihako.app.R
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val wheelColors = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
)
private val saturationColors = listOf(Color.White, Color.White.copy(alpha = 0f))

internal class ColorPickerState(initialHsv: FloatArray, initialHex: String) {
    var hsv by mutableStateOf(initialHsv)
        private set
    var hex by mutableStateOf(initialHex)
        private set
    val color get() = parseHexColor(hex)
    val shownColor get() = color ?: AndroidColor.HSVToColor(hsv)

    fun setHexValue(value: String) {
        hex = value
        color?.let { hsv = colorHsv(it) }
    }

    fun updateColor(value: FloatArray) {
        hsv = value
        hex = formatHexColor(AndroidColor.HSVToColor(value))
    }

    companion object {
        val saver = listSaver<ColorPickerState, Any>(
            save = { listOf(it.hsv, it.hex) },
            restore = { ColorPickerState(it[0] as FloatArray, it[1] as String) },
        )
    }
}

@Composable
internal fun rememberColorPicker(initialColor: Int) = rememberSaveable(saver = ColorPickerState.saver) {
    ColorPickerState(colorHsv(initialColor), formatHexColor(initialColor))
}

@Composable
internal fun ColorPickerDialog(
    @StringRes title: Int,
    initialColor: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
    extraControls: @Composable () -> Unit = {},
) {
    val picker = rememberColorPicker(initialColor)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacingMedium),
            ) {
                ColorPickerControls(picker)
                extraControls()
            }
        },
        confirmButton = {
            TextButton(enabled = picker.color != null, onClick = { picker.color?.let(onConfirm) }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
internal fun ColorSwatch(color: Color) {
    Spacer(
        Modifier.size(colorSwatchSize).background(color, CircleShape)
            .border(outlineWidth, MaterialTheme.colorScheme.outline, CircleShape),
    )
}

@Composable
internal fun ColorPickerControls(picker: ColorPickerState) {
    val hsv = picker.hsv
    val invalid = picker.hex.isNotBlank() && picker.color == null
    val shownColor = picker.shownColor
    Column(verticalArrangement = Arrangement.spacedBy(spacingMedium)) {
        OutlinedTextField(
            value = picker.hex,
            onValueChange = picker::setHexValue,
            modifier = Modifier.fillMaxWidth().showKeyboardOnTextTap(),
            textStyle = MaterialTheme.typography.bodyLarge,
            label = { Text(stringResource(R.string.theme_color_hex)) },
            leadingIcon = { ColorSwatch(Color(shownColor)) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
            ),
            singleLine = true,
            isError = invalid,
            supportingText = if (invalid) {
                { Text(stringResource(R.string.background_color_invalid)) }
            } else null,
        )
        ColorWheel(
            hue = hsv[0],
            saturation = hsv[1],
            selectedColor = Color(shownColor),
            modifier = Modifier.size(colorWheelSize).align(Alignment.CenterHorizontally),
            onChange = { hue, saturation -> picker.updateColor(floatArrayOf(hue, saturation, hsv[2])) },
        )
        Column {
            Text(
                stringResource(R.string.theme_color_brightness, (hsv[2] * 100).roundToInt()),
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = hsv[2],
                onValueChange = { brightness -> picker.updateColor(floatArrayOf(hsv[0], hsv[1], brightness)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Modifier.showKeyboardOnTextTap(): Modifier {
    val view = LocalView.current
    val keyboard = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.isImeVisible
    var focused by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }

    LaunchedEffect(taps, focused) {
        if (taps > 0 && focused) keyboard?.show()
    }
    LaunchedEffect(taps, focused, imeVisible) {
        if (taps > 0 && focused && imeVisible) {
            // Some input methods wait for a click on the editor to switch from physical to virtual mode.
            @Suppress("DEPRECATION")
            view.context.getSystemService(InputMethodManager::class.java)?.viewClicked(view)
        }
    }

    return onFocusChanged { focused = it.isFocused }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (waitForUpOrCancellation(PointerEventPass.Initial) != null) taps++
        }
    }
}

@Composable
private fun ColorWheel(
    hue: Float,
    saturation: Float,
    selectedColor: Color,
    onChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.theme_color_wheel)
    val update by rememberUpdatedState(onChange)
    Canvas(
        modifier.semantics { contentDescription = label }.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = (minOf(size.width, size.height) / 2f - wheelThumbRadius.toPx()).coerceAtLeast(1f)

                fun select(position: Offset) {
                    val difference = position - center
                    val angle = (atan2(difference.y, difference.x) * 180f / PI.toFloat() + 360f) % 360f
                    update(angle, (difference.getDistance() / radius).coerceIn(0f, 1f))
                }

                select(down.position)
                down.consume()
                drag(down.id) { change ->
                    select(change.position)
                    change.consume()
                }
            }
        },
    ) {
        val thumb = wheelThumbRadius.toPx()
        val radius = (size.minDimension / 2f - thumb).coerceAtLeast(1f)
        drawCircle(Brush.sweepGradient(wheelColors, center), center = center, radius = radius)
        drawCircle(Brush.radialGradient(saturationColors, center, radius), center = center, radius = radius)

        val radians = hue * PI.toFloat() / 180f
        val position = center + Offset(cos(radians), sin(radians)) * (radius * saturation)
        val border = outlineWidth.toPx()
        val colorRadius = thumb - border
        drawCircle(Color.Black, radius = thumb, center = position)
        drawCircle(selectedColor, radius = colorRadius, center = position)
        drawCircle(
            Color.White,
            radius = colorRadius - border / 2,
            center = position,
            style = Stroke(border),
        )
    }
}

private fun colorHsv(color: Int): FloatArray = FloatArray(3).also { AndroidColor.colorToHSV(color, it) }

internal fun formatHexColor(color: Int): String = String.format(Locale.ROOT, "#%06X", color and 0xFFFFFF)

private fun parseHexColor(value: String): Int? {
    val digits = value.trim().removePrefix("#")
    if (digits.length != 6 || digits.any { it !in "0123456789abcdefABCDEF" }) return null
    return 0xFF000000.toInt() or digits.toInt(16)
}
