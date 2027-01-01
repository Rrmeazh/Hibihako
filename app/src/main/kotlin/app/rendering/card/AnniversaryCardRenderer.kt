package io.hibihako.app.rendering.card

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextUtils
import android.text.style.AbsoluteSizeSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.core.graphics.withSave
import io.hibihako.app.data.storage.SquarePhotoCrop
import kotlin.math.roundToInt

private fun AnniversaryBackground.foreground(default: Color): Color = when {
    photo != null -> Color.White
    color != null -> if (Color(color).luminance() > 0.179f) Color.Black else Color.White
    else -> default
}

internal class CardMarquee(val text: StaticLayout, val top: Float) {
    val paddingTop: Int
    val paddingBottom: Int

    init {
        // Fallback glyphs can extend beyond the primary font's bounds.
        val bounds = text.text.inkBounds(text.paint)
        val metrics = text.paint.fontMetricsInt
        val baseline = text.getLineBaseline(0)
        paddingTop = (-minOf(metrics.top, bounds.top) - baseline).coerceAtLeast(0)
        paddingBottom = (baseline + maxOf(metrics.bottom, bounds.bottom) - text.height).coerceAtLeast(0)
    }
}

internal class CardRenderer(
    context: Context,
    private val card: CardOptions,
    private val width: Float,
    private val photo: Bitmap? = card.background.photo?.preview,
) {
    private val dimensions = card.dimensions
    private val compact = dimensions.mode == CardMode.Compact
    private val center = width / 2

    // Round to Canvas precision only after scaling to avoid shifting glyph edges.
    private fun scaled(fraction: Double) = (width * fraction).toFloat()

    private val margin = scaled(dimensions.marginFraction)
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
        val value = if (compact) card.title.value.replace('\n', ' ').replace('\r', ' ') else card.title.text
        val title = CardText(value, card.typeface, textColor, fonts.title, medium = !compact)
        if (compact) return title.line
        val text = SpannableStringBuilder(title.value)
        fun sizeLabel(start: Int, end: Int) {
            if (start < end) {
                text.setSpan(AbsoluteSizeSpan(fonts.direction), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        sizeLabel(0, card.title.prefix.trimEnd().length)
        sizeLabel(text.length - card.title.suffix.trimStart().length, text.length)
        return StaticLayout.Builder.obtain(text, 0, text.length, title.paint, contentWidth.roundToInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setMaxLines(3)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }

    private inner class TextRows(fonts: CardFontSizes) {
        val title = titleLayout(fonts)
        val date = CardText(card.date, card.typeface, if (compact) card.dateColor else textColor, fonts.date).line
        val dateScale = dimensions.mode.dateScale(date.width, contentWidth)
        val tagSize = fonts.tag
        val tagHeight = if (card.tag == null) 0f else fonts.tag * dimensions.tagHeightScale
        val iconSize = if (card.brandName == null) 0 else fonts.title.roundToInt()
        val height = title.height + date.height * dateScale + tagHeight + iconSize
    }

    private val rows = TextRows(card.fonts).let { measured ->
        val available = width * (1f - dimensions.spacing.panelMaxHeightFraction)
        val fonts = card.fonts.fitHeight(available, measured.height)
        if (fonts == card.fonts) measured else TextRows(fonts)
    }
    private val tagPadding = scaled(dimensions.tagPaddingFraction)
    private val dotSize = if (card.reminderDot == null) 0f else rows.tagSize * dimensions.reminderDotScale
    private val dotSpace = dotSize + dotSize / 2
    private val tagCenter = center + dotSpace / 2
    private val tag = card.tag?.let {
        val maxWidth = minOf(contentWidth - 2 * tagPadding - dotSpace, width * dimensions.tagWidthFraction)
        CardText(it, card.typeface, card.tagColors.text.toArgb(), rows.tagSize, medium = true, maxWidth = maxWidth)
    }
    private val layout = with(rows) {
        AnniversaryCardLayout(
            dimensions.spacing, width, title.height.toFloat(), date.height * dateScale, tagHeight, iconSize.toFloat(),
        )
    }
    // Compose scrolls only the overflowing lines, leaving the rest of the card stationary.
    val titleMarquee = rows.title.marqueeAt(layout.titleTop)
    val dateMarquee = rows.date.marqueeAt(layout.dateTop)

    private fun StaticLayout.marqueeAt(top: Float) =
        if (dimensions.mode.needsMarquee(width, contentWidth)) CardMarquee(this, top) else null

    private val panelWidth = if (card.countdownShape.rounded) contentWidth else width
    private val panel = card.countdownShape.path(panelWidth, layout.panelHeight).apply {
        offset((width - panelWidth) / 2, layout.panelTop)
    }
    private val countdown = run {
        val inset = card.countdownShape.inset(panelWidth, layout.panelHeight)
        val available = panelWidth - 2 * inset - width * dimensions.countdownInsetFraction
        val baseSize = minOf(
            width * dimensions.countdownSideFraction,
            layout.panelHeight * dimensions.countdownHeightFraction,
        )
        val size = baseSize * dimensions.countdownScale
        CountdownText(card, if (custom) textColor else card.panelTextColor, size.toFloat(), available, layout.panelHeight)
    }
    private val tagHalfWidth = (tag?.width ?: 0f) / 2 + tagPadding
    private val drawBrand: (Canvas.() -> Unit)? = card.brandName?.let { label ->
        val iconSize = rows.iconSize
        val size = width * dimensions.brandTextFraction
        val iconGap = size * dimensions.brandIconGapScale
        val name = CardText(label, card.typeface, textColor, size, medium = true, maxWidth = contentWidth - iconSize - iconGap)
        val nameWidth = name.width
        val start = ((width - iconSize - iconGap - nameWidth) / 2).roundToInt()
        val top = layout.brandTop.roundToInt()
        val icon = card.customIcon?.let {
            RoundedBitmapDrawableFactory.create(context.resources, it).apply {
                cornerRadius = iconSize * dimensions.iconCornerFraction
            }
        } ?: context.applicationInfo.loadIcon(context.packageManager).mutate()
        icon.setBounds(start, top, start + iconSize, top + iconSize)
        fun Canvas.() {
            icon.draw(this)
            name.drawCentered(this, start + iconSize + iconGap + nameWidth / 2, top + iconSize / 2f)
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
                tagCenter - tagHalfWidth, tagTop, tagCenter + tagHalfWidth, tagTop + rows.tagHeight,
                radius, radius, paint,
            )
            tag.drawCentered(this, tagCenter, tagTop + radius)
            card.reminderDot?.let {
                paint.color = it.color.toArgb()
                drawCircle(tagCenter - tagHalfWidth - dotSize, tagTop + radius, dotSize / 2, paint)
            }
        }
        drawBrand?.invoke(this)
    }
}

private class CountdownText(card: CardOptions, color: Int, size: Float, width: Float, height: Float) {
    private val number = CardText(card.countdown.value, card.typeface, color, size, medium = true)
    private val digits = number.paint
    private val labelSize = size * card.dimensions.countdownLabelScale
    private val prefix = CardText(card.countdown.prefix, card.typeface, color, labelSize)
    private val suffix = CardText(card.countdown.suffix, card.typeface, color, labelSize)
    private val numberWidth: Float
    private val prefixWidth: Float
    private val totalWidth: Float

    init {
        if (card.isToday && card.dimensions.mode == CardMode.Standard) {
            // Match the visible height of the localized label to the digits in the same line box.
            val zero = CardText("0", card.typeface, color, size, medium = true)
            val digitHeight = zero.value.inkBounds(zero.paint).height()
            val bounds = number.value.inkBounds(digits)
            if (!bounds.isEmpty && digitHeight > 0) digits.textSize *= digitHeight.toFloat() / bounds.height()
        }
        val measured = number.width + prefix.width + suffix.width
        val fit = minOf(1f, width.coerceAtLeast(1f) / measured, height / (digits.descent() - digits.ascent()))
        digits.textSize *= fit
        prefix.paint.textSize *= fit
        suffix.paint.textSize *= fit
        prefixWidth = prefix.width
        numberWidth = number.width
        totalWidth = prefixWidth + numberWidth + suffix.width
    }

    fun draw(canvas: Canvas, center: Float, centerY: Float) {
        val x = center - totalWidth / 2
        val y = centerY - (digits.ascent() + digits.descent()) / 2
        prefix.draw(canvas, x, y)
        number.draw(canvas, x + prefixWidth, y)
        suffix.draw(canvas, x + prefixWidth + numberWidth, y)
    }
}
