package io.hibihako.app.rendering.card

import android.graphics.Path
import io.hibihako.app.data.ArrowDirection
import io.hibihako.app.ui.panelCornerFraction
import io.hibihako.app.ui.stripDepthFraction
import io.hibihako.app.ui.stripInsetHeightFraction
import io.hibihako.app.ui.stripInsetWidthFraction
import io.hibihako.app.ui.stripStrokeFraction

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
