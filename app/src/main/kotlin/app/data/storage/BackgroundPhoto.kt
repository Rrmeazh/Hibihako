package io.hibihako.app.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class LoadedBackgroundPhoto(val bitmap: Bitmap, val originalShortSide: Int)

internal data class BackgroundImage(
    val preview: Bitmap,
    val pixelSize: Int,
    val uri: Uri? = null,
    val selection: SquarePhotoCrop? = null,
)

internal object BackgroundPhoto {
    private const val previewMaxDimension = 1600

    fun crop(bitmap: Bitmap, selection: SquarePhotoCrop): Bitmap {
        val bounds = selection.bounds(bitmap.width, bitmap.height)
        return Bitmap.createBitmap(bitmap, bounds.left, bounds.top, bounds.side, bounds.side)
    }

    suspend fun load(context: Context, uri: Uri): LoadedBackgroundPhoto = withContext(Dispatchers.IO) {
        decode(context, uri, previewMaxDimension, selection = null)
    }

    suspend fun fullSize(context: Context, image: BackgroundImage): Bitmap = withContext(Dispatchers.IO) {
        val uri = image.uri ?: return@withContext image.preview
        decode(context, uri, maxDimension = null, selection = image.selection).bitmap
    }

    private fun decode(
        context: Context,
        uri: Uri,
        maxDimension: Int?,
        selection: SquarePhotoCrop?,
    ): LoadedBackgroundPhoto = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            var originalShortSide = 0
            val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                originalShortSide = minOf(info.size.width, info.size.height)
                val largestSide = maxOf(info.size.width, info.size.height)
                if (maxDimension != null && largestSide > maxDimension) {
                    decoder.setTargetSize(
                        (info.size.width.toLong() * maxDimension / largestSide).toInt().coerceAtLeast(1),
                        (info.size.height.toLong() * maxDimension / largestSide).toInt().coerceAtLeast(1),
                    )
                }
                if (selection != null) {
                    val crop = selection.bounds(info.size.width, info.size.height)
                    decoder.setCrop(Rect(crop.left, crop.top, crop.left + crop.side, crop.top + crop.side))
                }
            }
            LoadedBackgroundPhoto(bitmap, originalShortSide)
        } else {
            loadLegacy(context, uri, maxDimension, selection)
        }
    } catch (error: OutOfMemoryError) {
        throw IOException("Not enough memory to load this photo", error)
    }

    private fun loadLegacy(
        context: Context,
        uri: Uri,
        maxDimension: Int?,
        selection: SquarePhotoCrop?,
    ): LoadedBackgroundPhoto {
        val resolver = context.contentResolver
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        if (options.outWidth <= 0 || options.outHeight <= 0) throw IOException("Invalid image")
        val originalShortSide = minOf(options.outWidth, options.outHeight)

        options.inJustDecodeBounds = false
        options.inSampleSize = 1
        while (maxDimension != null && maxOf(options.outWidth, options.outHeight) / options.inSampleSize > maxDimension) {
            options.inSampleSize *= 2
        }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Could not decode image")
        val orientation = try {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        } catch (_: IOException) {
            null
        }
        val transform = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    setRotate(90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    setRotate(-90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
            }
        }
        val oriented = if (transform.isIdentity) bitmap else {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
        }
        return LoadedBackgroundPhoto(selection?.let { crop(oriented, it) } ?: oriented, originalShortSide)
    }
}
