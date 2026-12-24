package io.hibihako.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.RelativeSizeSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.core.graphics.withSave
import io.hibihako.app.data.BackgroundPhoto
import io.hibihako.app.data.SquarePhotoCrop
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class CardOptions(
    val mode: CardMode,
    val typeface: Typeface?,
    val title: String,
    val direction: String?,
    val unit: String?,
    val countdownShape: CountdownShape,
    val countdown: String,
    val date: String,
    val tag: String?,
    val brandName: String?,
    val customIcon: Bitmap?,
    val background: AnniversaryBackground,
    val surfaceColor: Int,
    val textColor: Int,
    val dateColor: Int,
    val tagColors: TagColors,
    val panelColor: Int,
    val panelTextColor: Int,
) {
    val description get() = listOfNotNull(title, direction, countdown, unit, date, tag, brandName).joinToString(" ")
}

internal suspend fun renderShareExport(context: Context, options: CardOptions, resolution: Int): Bitmap =
    withContext(Dispatchers.Default) {
        try {
            val photo = options.background.photo?.let { BackgroundPhoto.fullSize(context, it) }
            val bitmap = Bitmap.createBitmap(resolution, resolution, Bitmap.Config.ARGB_8888)
            CardRenderer(context, options, resolution.toFloat(), photo = photo).draw(Canvas(bitmap))
            bitmap
        } catch (error: OutOfMemoryError) {
            throw IOException("Not enough memory to render this image", error)
        }
    }

// Prepare text and paths once per card size. Only the export target needs a full-card bitmap.
internal class CardRenderer(
    context: Context,
    private val card: CardOptions,
    side: Float,
    private val photo: Bitmap? = card.background.photo?.preview,
) {
    private val compact = card.mode == CardMode.Compact
    // Use the same coordinates for measurement at every size to preserve line breaks.
    // Only the canvas transform depends on the physical side.
    private val width = 1080f
    private val scale = side / width
    private val center = width / 2
    private val textScale = if (compact) 1f else 1.20f
    // Grid font sizes are proportions of a nominal 180-unit square, independent of font scale.
    private val gridUnit = width / 180f
    private val margin = if (compact) 12 * gridUnit else width * 0.09f
    private val contentWidth = width - 2 * margin
    private val foreground = card.background.foreground(Color(card.textColor))
    private val custom = card.background.isCustom
    private val textColor = foreground.toArgb()
    private val panelColor = if (custom) foreground.copy(alpha = 0.16f).toArgb() else card.panelColor
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val photoSource = photo?.let {
        val crop = SquarePhotoCrop().bounds(it.width, it.height)
        Rect(crop.left, crop.top, crop.left + crop.side, crop.top + crop.side)
    }
    private val bounds = RectF(0f, 0f, width, width)

    private val titleSize = if (compact) homeEventNameSize.value * gridUnit else width / 18 * textScale
    private val title = run {
        val titlePaint = card.textPaint(textColor, titleSize, medium = !compact)
        val text = SpannableStringBuilder(card.title)
        if (!compact && card.direction != null) {
            text.append(' ')
            text.append(card.direction, RelativeSizeSpan(16f / 24f), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        StaticLayout.Builder.obtain(text, 0, text.length, titlePaint, contentWidth.roundToInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setMaxLines(if (compact) 1 else 3)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }
    private val titleHeight = if (compact) maxOf(title.height.toFloat(), titleSize * 1.5f) else title.height.toFloat()
    private val dateSize = if (compact) homeEventDateSize.value * gridUnit else width / 24 * textScale
    private val datePaint = card.textPaint(if (compact) card.dateColor else textColor, dateSize).apply {
        val measured = measureText(card.date)
        if (measured > contentWidth) textSize *= contentWidth / measured
    }
    private val dateBounds = Rect().also { datePaint.getTextBounds(card.date, 0, card.date.length, it) }
    private val dateHeight = maxOf(dateSize, dateBounds.height().toFloat())
    private val tagPadding = if (compact) 9 * gridUnit else width * 0.032f
    private val tagPaint = card.textPaint(
        card.tagColors.text.toArgb(),
        if (compact) 11 * gridUnit else width / 30 * textScale,
        medium = true,
    )
    private val tag = card.tag?.let {
        val maxWidth = minOf(contentWidth - 2 * tagPadding, width * 0.7f)
        TextUtils.ellipsize(it, tagPaint, maxWidth, TextUtils.TruncateAt.END).toString()
    }
    private val tagHeight = if (tag == null) 0f else tagPaint.textSize * 2
    private val iconSize = if (card.brandName == null) 0 else (width / 18 * textScale).roundToInt()
    private val layout = AnniversaryCardLayout(card.mode, width, titleHeight, dateHeight, tagHeight, iconSize.toFloat())

    private val panelWidth = if (card.countdownShape.rounded) contentWidth else width
    private val panel = card.countdownShape.path(panelWidth, layout.panelHeight).apply {
        offset((width - panelWidth) / 2, layout.panelTop)
    }
    private val countdown = run {
        val inset = card.countdownShape.inset(panelWidth, layout.panelHeight)
        val available = panelWidth - 2 * inset - width * 0.03f
        val size = minOf(width * 0.2f, layout.panelHeight * 0.56f) * textScale
        CountdownText(card, if (custom) textColor else card.panelTextColor, size, available, layout.panelHeight)
    }
    private val tagHalfWidth = tagPaint.measureText(tag.orEmpty()) / 2 + tagPadding
    private val drawBrand: (Canvas.() -> Unit)? = card.brandName?.let { label ->
        val brandPaint = card.textPaint(textColor, width * 0.032f * textScale, medium = true)
        val iconGap = brandPaint.textSize / 2
        val name = TextUtils.ellipsize(label, brandPaint, contentWidth - iconSize - iconGap, TextUtils.TruncateAt.END).toString()
        val nameWidth = brandPaint.measureText(name)
        val start = ((width - iconSize - iconGap - nameWidth) / 2).roundToInt()
        val top = layout.brandTop.roundToInt()
        val icon = card.customIcon?.let {
            RoundedBitmapDrawableFactory.create(context.resources, it).apply { cornerRadius = iconSize / 4f }
        } ?: context.applicationInfo.loadIcon(context.packageManager).mutate()
        icon.setBounds(start, top, start + iconSize, top + iconSize)
        fun Canvas.() {
            icon.draw(this)
            drawCentered(name, start + iconSize + iconGap + nameWidth / 2, top + iconSize / 2f, brandPaint)
        }
    }

    fun draw(canvas: Canvas) = canvas.withSave {
        scale(scale, scale)
        clipRect(bounds)
        drawColor(card.background.color ?: card.surfaceColor)
        if (photo != null) {
            drawBitmap(photo, photoSource, bounds, paint)
            drawColor(0x8C000000.toInt())
        }
        withSave {
            translate(margin, layout.titleTop + (titleHeight - title.height) / 2)
            title.draw(this)
        }
        paint.color = panelColor
        drawPath(panel, paint)
        countdown.draw(this, center, layout.panelTop + layout.panelHeight / 2)
        val dateY = layout.dateTop + dateHeight / 2 - dateBounds.exactCenterY()
        drawText(card.date, center - datePaint.measureText(card.date) / 2, dateY, datePaint)
        if (tag != null) {
            val tagTop = layout.tagTop
            val radius = tagHeight / 2
            fun drawTagLayer(color: Color, inset: Float) {
                paint.color = color.toArgb()
                drawRoundRect(
                    center - tagHalfWidth + inset, tagTop + inset,
                    center + tagHalfWidth - inset, tagTop + tagHeight - inset,
                    radius - inset, radius - inset, paint,
                )
            }
            val border = card.tagColors.border
            if (border != null) drawTagLayer(border, 0f)
            drawTagLayer(card.tagColors.fill, if (border == null) 0f else tagHeight / 22)
            drawCentered(tag, center, tagTop + radius, tagPaint)
        }
        drawBrand?.invoke(this)
    }
}

private class CountdownText(card: CardOptions, color: Int, size: Float, width: Float, height: Float) {
    private val number = card.countdown
    private val prefix = if (card.unit != null) "${card.direction} " else ""
    private val suffix = card.unit?.let { " $it" }.orEmpty()
    private val digits = card.textPaint(color, size, medium = true)
    private val label = card.textPaint(color, size / 2)
    private val numberWidth: Float
    private val prefixWidth: Float
    private val totalWidth: Float

    init {
        if (card.direction == null && card.mode == CardMode.Standard) {
            // Match the visible height of 今天 to the digits in the same line box.
            val bounds = Rect()
            digits.getTextBounds("0", 0, 1, bounds)
            val digitHeight = bounds.height()
            digits.getTextBounds(number, 0, number.length, bounds)
            if (!bounds.isEmpty && digitHeight > 0) digits.textSize *= digitHeight.toFloat() / bounds.height()
        }
        val measured = digits.measureText(number) + label.measureText(prefix) + label.measureText(suffix)
        val fit = minOf(1f, width.coerceAtLeast(1f) / measured, height / (digits.descent() - digits.ascent()))
        digits.textSize *= fit
        label.textSize *= fit
        prefixWidth = label.measureText(prefix)
        numberWidth = digits.measureText(number)
        totalWidth = prefixWidth + numberWidth + label.measureText(suffix)
    }

    fun draw(canvas: Canvas, center: Float, centerY: Float) {
        val x = center - totalWidth / 2
        val y = centerY - (digits.ascent() + digits.descent()) / 2
        canvas.drawText(prefix, x, y, label)
        canvas.drawText(number, x + prefixWidth, y, digits)
        canvas.drawText(suffix, x + prefixWidth + numberWidth, y, label)
    }
}

private fun CardOptions.textPaint(color: Int, size: Float, medium: Boolean = false) =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = this@textPaint.typeface ?: Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
    }

private fun Canvas.drawCentered(text: String, x: Float, centerY: Float, paint: TextPaint) {
    drawText(text, x - paint.measureText(text) / 2f, centerY - (paint.ascent() + paint.descent()) / 2f, paint)
}
