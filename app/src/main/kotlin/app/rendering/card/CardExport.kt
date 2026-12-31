package io.hibihako.app.rendering.card

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import io.hibihako.app.data.storage.BackgroundPhoto
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun renderShareExport(context: Context, options: CardOptions, previewSide: Int, resolution: Int): Bitmap =
    withContext(Dispatchers.Default) {
        try {
            val photo = options.background.photo?.let { BackgroundPhoto.fullSize(context, it) }
            val bitmap = Bitmap.createBitmap(resolution, resolution, Bitmap.Config.ARGB_8888)
            // Lay out at the preview size, then draw directly into the full-resolution bitmap.
            val scale = resolution.toFloat() / previewSide
            val canvas = Canvas(bitmap).apply { scale(scale, scale) }
            CardRenderer(context, options, previewSide.toFloat(), photo).draw(canvas)
            bitmap
        } catch (error: OutOfMemoryError) {
            throw IOException("Not enough memory to render this image", error)
        }
    }
