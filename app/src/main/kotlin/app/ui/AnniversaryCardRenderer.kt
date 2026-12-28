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
import android.text.style.AbsoluteSizeSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.core.graphics.withSave
import io.hibihako.app.data.BackgroundPhoto
import io.hibihako.app.data.SquarePhotoCrop
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class CardOptions(
    val mode: CardMode,
    val fonts: CardFontSizes,
    val typeface: Typeface?,
    val title: HighlightedText,
    val isToday: Boolean,
    val countdownShape: CountdownShape,
    val countdown: HighlightedText,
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
    val description get() = listOfNotNull(title.text, countdown.text, date, tag, brandName).joinToString(" ")
}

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

internal class CardMarquee(val text: StaticLayout, val top: Float)

internal class CardRenderer(
    context: Context,
    private val card: CardOptions,
    private val width: Float,
    private val photo: Bitmap? = card.background.photo?.preview,
) {
    private val compact = card.mode == CardMode.Compact
    private val center = width / 2

    // Round to Canvas precision only after scaling to avoid shifting glyph edges.
    private fun scaled(fraction: Double) = (width * fraction).toFloat()

    private val margin = scaled(card.mode.marginFraction)
    val contentWidth = width - 2 * margin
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

    private fun titleLayout(fonts: CardFontSizes): StaticLayout {
        val titlePaint = card.textPaint(textColor, fonts.title, medium = !compact)
        if (compact) return singleLine(card.title.value.replace('\n', ' ').replace('\r', ' '), titlePaint)
        val text = SpannableStringBuilder(card.title.text)
        fun sizeLabel(start: Int, end: Int) {
            if (start < end) {
                text.setSpan(AbsoluteSizeSpan(fonts.direction), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        sizeLabel(0, card.title.prefix.trimEnd().length)
        sizeLabel(text.length - card.title.suffix.trimStart().length, text.length)
        return StaticLayout.Builder.obtain(text, 0, text.length, titlePaint, contentWidth.roundToInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setMaxLines(3)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }

    private inner class TextRows(fonts: CardFontSizes) {
        val title = titleLayout(fonts)
        val date = singleLine(card.date, card.textPaint(if (compact) card.dateColor else textColor, fonts.date))
        val dateScale = card.mode.dateScale(date.width, contentWidth)
        val tagPaint = card.textPaint(card.tagColors.text.toArgb(), fonts.tag, medium = true)
        val tagHeight = if (card.tag == null) 0f else fonts.tag * squareTagHeightScale
        val iconSize = if (card.brandName == null) 0 else fonts.title.roundToInt()
        val height = title.height + date.height * dateScale + tagHeight + iconSize
    }

    private val rows = TextRows(card.fonts).let { measured ->
        val fonts = card.fonts.fitHeight(width, measured.height)
        if (fonts == card.fonts) measured else TextRows(fonts)
    }
    private val tagPadding = scaled(card.mode.tagPaddingFraction)
    private val tag = card.tag?.let {
        val maxWidth = minOf(contentWidth - 2 * tagPadding, width * squareTagWidthFraction)
        TextUtils.ellipsize(it, rows.tagPaint, maxWidth, TextUtils.TruncateAt.END).toString()
    }
    private val layout = with(rows) {
        AnniversaryCardLayout(card.mode, width, title.height.toFloat(), date.height * dateScale, tagHeight, iconSize.toFloat())
    }
    // Compose scrolls only the overflowing lines, leaving the rest of the card stationary.
    val titleMarquee = rows.title.marqueeAt(layout.titleTop)
    val dateMarquee = rows.date.marqueeAt(layout.dateTop)

    private fun StaticLayout.marqueeAt(top: Float) =
        if (card.mode.needsMarquee(width, contentWidth)) CardMarquee(this, top) else null

    private val panelWidth = if (card.countdownShape.rounded) contentWidth else width
    private val panel = card.countdownShape.path(panelWidth, layout.panelHeight).apply {
        offset((width - panelWidth) / 2, layout.panelTop)
    }
    private val countdown = run {
        val inset = card.countdownShape.inset(panelWidth, layout.panelHeight)
        val available = panelWidth - 2 * inset - width * countdownInsetFraction
        val baseSize = minOf(width * countdownSideFraction, layout.panelHeight * countdownHeightFraction)
        val size = baseSize * card.mode.countdownScale
        CountdownText(card, if (custom) textColor else card.panelTextColor, size.toFloat(), available, layout.panelHeight)
    }
    private val tagHalfWidth = rows.tagPaint.measureText(tag.orEmpty()) / 2 + tagPadding
    private val drawBrand: (Canvas.() -> Unit)? = card.brandName?.let { label ->
        val iconSize = rows.iconSize
        val brandPaint = card.textPaint(textColor, width * brandTextFraction, medium = true)
        val iconGap = brandPaint.textSize * brandIconGapScale
        val name = TextUtils.ellipsize(label, brandPaint, contentWidth - iconSize - iconGap, TextUtils.TruncateAt.END).toString()
        val nameWidth = brandPaint.measureText(name)
        val start = ((width - iconSize - iconGap - nameWidth) / 2).roundToInt()
        val top = layout.brandTop.roundToInt()
        val icon = card.customIcon?.let {
            RoundedBitmapDrawableFactory.create(context.resources, it).apply {
                cornerRadius = iconSize * (appIconCornerPercent / 100f)
            }
        } ?: context.applicationInfo.loadIcon(context.packageManager).mutate()
        icon.setBounds(start, top, start + iconSize, top + iconSize)
        fun Canvas.() {
            icon.draw(this)
            drawCentered(name, start + iconSize + iconGap + nameWidth / 2, top + iconSize / 2f, brandPaint)
        }
    }

    fun draw(canvas: Canvas) = canvas.withSave {
        clipRect(bounds)
        drawColor(card.background.color ?: card.surfaceColor)
        if (photo != null) {
            drawBitmap(photo, photoSource, bounds, paint)
            drawColor(0x8C000000.toInt())
        }
        if (titleMarquee == null) withSave {
            translate(center - rows.title.width / 2f, layout.titleTop)
            rows.title.draw(this)
        }
        paint.color = panelColor
        drawPath(panel, paint)
        countdown.draw(this, center, layout.panelTop + layout.panelHeight / 2)
        if (dateMarquee == null) withSave {
            translate(center - rows.date.width * rows.dateScale / 2f, layout.dateTop)
            scale(rows.dateScale, rows.dateScale)
            rows.date.draw(this)
        }
        if (tag != null) {
            val tagTop = layout.tagTop
            val radius = rows.tagHeight / 2
            paint.color = card.tagColors.fill.toArgb()
            drawRoundRect(
                center - tagHalfWidth, tagTop, center + tagHalfWidth, tagTop + rows.tagHeight,
                radius, radius, paint,
            )
            drawCentered(tag, center, tagTop + radius, rows.tagPaint)
        }
        drawBrand?.invoke(this)
    }
}

private fun singleLine(text: String, paint: TextPaint): StaticLayout {
    val width = ceil(Layout.getDesiredWidth(text, paint)).toInt().coerceAtLeast(1)
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setIncludePad(false)
        .setMaxLines(1)
        .build()
}

private class CountdownText(card: CardOptions, color: Int, size: Float, width: Float, height: Float) {
    private val number = card.countdown.value
    private val prefix = card.countdown.prefix
    private val suffix = card.countdown.suffix
    private val digits = card.textPaint(color, size, medium = true)
    private val label = card.textPaint(color, size * countdownLabelScale)
    private val numberWidth: Float
    private val prefixWidth: Float
    private val totalWidth: Float

    init {
        if (card.isToday && card.mode == CardMode.Standard) {
            // Match the visible height of the localized label to the digits in the same line box.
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
        typeface = this@textPaint.typeface?.forWeight(if (medium) FontWeight.Medium else FontWeight.Normal)
            ?: Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
    }

private fun Canvas.drawCentered(text: String, x: Float, centerY: Float, paint: TextPaint) {
    drawText(text, x - paint.measureText(text) / 2f, centerY - (paint.ascent() + paint.descent()) / 2f, paint)
}
