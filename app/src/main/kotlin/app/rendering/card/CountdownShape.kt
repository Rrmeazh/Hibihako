package io.hibihako.app.rendering.card

import android.graphics.Path
import io.hibihako.app.data.preferences.ArrowDirection

internal class CountdownStrip(
    val insetHeightFraction: Float,
    val insetWidthFraction: Float,
    val strokeFraction: Float,
    val depthFraction: Float,
    val cornerFraction: Float,
)

internal data class CountdownShape(
    private val arrow: ArrowDirection?,
    val rounded: Boolean,
    private val strip: CountdownStrip,
) {
    fun inset(width: Float, height: Float): Float =
        if (rounded || arrow == null) 0f
        else minOf(height * strip.insetHeightFraction, width * strip.insetWidthFraction)

    fun path(width: Float, height: Float): Path = Path().apply {
        if (rounded) {
            val radius = height * strip.cornerFraction
            addRoundRect(0f, 0f, width, height, radius, radius, Path.Direction.CW)
            return@apply
        }
        addRect(0f, 0f, width, height, Path.Direction.CW)
        if (arrow == null) return@apply

        // Cut two parallel chevrons through the strip so photos show through as well.
        fillType = Path.FillType.EVEN_ODD
        val side = inset(width, height)
        val stroke = side * strip.strokeFraction
        val depth = side * strip.depthFraction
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
