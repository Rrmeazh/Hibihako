package io.hibihako.app.ui

import android.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.hibihako.app.data.ArrowDirection

internal fun countdownArrow(distance: Long, futureArrow: ArrowDirection): ArrowDirection? = when {
    distance == 0L -> null
    distance > 0 -> futureArrow
    futureArrow == ArrowDirection.Right -> ArrowDirection.Left
    else -> ArrowDirection.Right
}

internal data class ListCountdownShape(private val arrow: ArrowDirection?) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val (width, height) = size
        val path = Path()
        if (arrow == null) {
            path.addRoundRect(0f, 0f, width, height, height / 2, height / 2, Path.Direction.CW)
        } else {
            // Keep the notch inside the text padding at large font scales.
            val depth = minOf(
                height * arrowHeightFraction,
                width * arrowWidthFraction,
                with(density) { arrowMaxDepth.toPx() },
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

internal data class CountdownShape(private val arrow: ArrowDirection?, val rounded: Boolean) {
    fun inset(width: Float, height: Float): Float =
        if (rounded || arrow == null) 0f else minOf(height * stripInsetHeightFraction, width * stripInsetWidthFraction)

    fun path(width: Float, height: Float): Path = Path().apply {
        if (rounded) {
            val radius = height * panelCornerFraction
            addRoundRect(0f, 0f, width, height, radius, radius, Path.Direction.CW)
            return@apply
        }
        addRect(0f, 0f, width, height, Path.Direction.CW)
        if (arrow == null) return@apply

        // Cut two parallel chevrons through the strip so photos show through as well.
        fillType = Path.FillType.EVEN_ODD
        val side = inset(width, height)
        val stroke = side * stripStrokeFraction
        val depth = side * stripDepthFraction
        fun cutout(start: Float) {
            val edge = start + if (arrow == ArrowDirection.Right) 0f else depth
            val point = start + if (arrow == ArrowDirection.Right) depth else 0f
            moveTo(edge, 0f)
            lineTo(point, height / 2)
            lineTo(edge, height)
            lineTo(edge + stroke, height)
            lineTo(point + stroke, height / 2)
            lineTo(edge + stroke, 0f)
            close()
        }
        cutout(side - depth - stroke)
        cutout(width - side)
    }
}
