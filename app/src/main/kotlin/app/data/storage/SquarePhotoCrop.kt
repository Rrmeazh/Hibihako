package io.hibihako.app.data.storage

import kotlin.math.roundToInt

internal data class PhotoCropBounds(val left: Int, val top: Int, val side: Int)

internal data class SquarePhotoCrop(
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val zoom: Float = 1f,
) {
    fun pixelSize(shortestSide: Int): Int =
        (shortestSide / zoom).roundToInt().coerceIn(1, shortestSide)

    fun bounds(width: Int, height: Int): PhotoCropBounds {
        val side = pixelSize(minOf(width, height))
        return PhotoCropBounds(
            left = (centerX * width - side / 2f).roundToInt().coerceIn(0, width - side),
            top = (centerY * height - side / 2f).roundToInt().coerceIn(0, height - side),
            side = side,
        )
    }

    fun transform(
        width: Int,
        height: Int,
        anchorX: Float,
        anchorY: Float,
        panX: Float,
        panY: Float,
        zoomChange: Float,
    ): SquarePhotoCrop {
        val nextZoom = (zoom * zoomChange).coerceIn(1f, maxZoom)
        val shortest = minOf(width, height)
        val oldSide = shortest / zoom
        val nextSide = shortest / nextZoom
        val half = nextSide / 2f
        val x = centerX * width + anchorX * (oldSide - nextSide) - panX * nextSide
        val y = centerY * height + anchorY * (oldSide - nextSide) - panY * nextSide
        return SquarePhotoCrop(
            centerX = x.coerceIn(half, width - half) / width,
            centerY = y.coerceIn(half, height - half) / height,
            zoom = nextZoom,
        )
    }

    companion object {
        const val maxZoom = 5f
    }
}
