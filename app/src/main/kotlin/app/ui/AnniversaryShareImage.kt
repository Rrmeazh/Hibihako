package io.hibihako.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.hibihako.app.data.BackgroundPhoto
import io.hibihako.app.data.SquarePhotoCrop
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val designSize = 1080

internal fun renderSharePreview(context: Context, image: AnniversaryShareImage, resolution: Int): Bitmap =
    renderAnniversaryShareImage(context, image, minOf(resolution, designSize), image.background.photo?.preview)

internal suspend fun renderShareExport(context: Context, image: AnniversaryShareImage, resolution: Int): Bitmap =
    withContext(Dispatchers.Default) {
        try {
            val photo = image.background.photo?.let { BackgroundPhoto.fullSize(context, it) }
            renderAnniversaryShareImage(context, image, resolution, photo)
        } catch (error: OutOfMemoryError) {
            throw IOException("Not enough memory to render this image", error)
        }
    }

internal data class AnniversaryShareImage(
    val title: String,
    val countdown: String,
    val date: String,
    val tag: String?,
    val brandName: String?,
    val background: AnniversaryBackground,
    val surfaceColor: Int,
    val textColor: Int,
    val panelColor: Int,
    val panelTextColor: Int,
)

private fun renderAnniversaryShareImage(
    context: Context,
    image: AnniversaryShareImage,
    resolution: Int,
    photo: Bitmap?,
): Bitmap {
    val bitmap = Bitmap.createBitmap(resolution, resolution, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val scale = resolution.toFloat() / designSize
    canvas.scale(scale, scale)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val foreground = image.background.foreground(Color(image.textColor))
    val custom = image.background.isCustom
    val textColor = foreground.toArgb()
    val panelColor = if (custom) foreground.copy(alpha = 0.16f).toArgb() else image.panelColor
    val panelText = if (custom) textColor else image.panelTextColor

    canvas.drawColor(image.background.color ?: image.surfaceColor)
    photo?.let {
        val crop = SquarePhotoCrop().bounds(photo.width, photo.height)
        val source = Rect(crop.left, crop.top, crop.left + crop.side, crop.top + crop.side)
        canvas.drawBitmap(photo, source, Rect(0, 0, designSize, designSize), paint)
        canvas.drawColor(0x8C000000.toInt())
    }

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 60f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    val title = StaticLayout.Builder.obtain(image.title, 0, image.title.length, titlePaint, 888)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setIncludePad(false)
        .setMaxLines(3)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()
    canvas.save()
    canvas.translate(96f, 46f + (230f - title.height) / 2f)
    title.draw(canvas)
    canvas.restore()

    paint.color = panelColor
    canvas.drawRoundRect(RectF(96f, 292f, 984f, 688f), 54f, 54f, paint)
    val countdownPaint = textPaint(panelText, 216f, medium = true)
    val measuredWidth = countdownPaint.measureText(image.countdown)
    if (measuredWidth > 772f) countdownPaint.textSize *= 772f / measuredWidth
    canvas.drawCentered(image.countdown, 540f, 490f, countdownPaint)

    canvas.drawCentered(image.date, 540f, 766f, textPaint(textColor, 44f))
    image.tag?.let { tag ->
        val tagPaint = textPaint(textColor, 36f, medium = true)
        val visibleTag = TextUtils.ellipsize(tag, tagPaint, 760f, TextUtils.TruncateAt.END).toString()
        val halfWidth = tagPaint.measureText(visibleTag) / 2f + 34f
        paint.color = foreground.copy(alpha = 0.13f).toArgb()
        canvas.drawRoundRect(RectF(540f - halfWidth, 826f, 540f + halfWidth, 898f), 36f, 36f, paint)
        canvas.drawCentered(visibleTag, 540f, 862f, tagPaint)
    }

    image.brandName?.let { name ->
        val brandPaint = textPaint(textColor, 34f, medium = true)
        val nameWidth = brandPaint.measureText(name)
        val iconSize = 60
        val gap = 17
        val start = ((designSize - (iconSize + gap + nameWidth)) / 2f).toInt()
        val icon = context.applicationInfo.loadIcon(context.packageManager).mutate()
        icon.setBounds(start, 962, start + iconSize, 962 + iconSize)
        icon.draw(canvas)
        canvas.drawCentered(name, start + iconSize + gap + nameWidth / 2f, 992f, brandPaint)
    }
    return bitmap
}

private fun textPaint(color: Int, size: Float, medium: Boolean = false) =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
    }

private fun Canvas.drawCentered(text: String, x: Float, centerY: Float, paint: TextPaint) {
    drawText(text, x - paint.measureText(text) / 2f, centerY - (paint.ascent() + paint.descent()) / 2f, paint)
}
