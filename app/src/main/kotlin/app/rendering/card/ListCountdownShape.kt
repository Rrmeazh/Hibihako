package io.hibihako.app.rendering.card

import android.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import io.hibihako.app.data.preferences.ArrowDirection

internal data class ListCountdownShape(
    private val arrow: ArrowDirection?,
    private val maxDepth: Dp,
    private val heightFraction: Float,
    private val widthFraction: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val (width, height) = size
        val path = Path()
        if (arrow == null) {
            path.addRoundRect(0f, 0f, width, height, height / 2, height / 2, Path.Direction.CW)
        } else {
            // Keep the notch inside the text padding at large font scales.
            val depth = minOf(
                height * heightFraction,
                width * widthFraction,
                with(density) { maxDepth.toPx() },
            )
            val tip = if (arrow == ArrowDirection.Right) width else 0f
            val tail = width - tip
            val shoulder = if (arrow == ArrowDirection.Right) width - depth else depth
            path.moveTo(tail, 0f)
            path.lineTo(shoulder, 0f)
            path.lineTo(tip, height / 2)
            path.lineTo(shoulder, height)
            path.lineTo(tail, height)
            path.lineTo(width - shoulder, height / 2)
            path.close()
        }
        return Outline.Generic(path.asComposePath())
    }
}
