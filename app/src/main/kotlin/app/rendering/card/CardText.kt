package io.hibihako.app.rendering.card

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.TypefaceSpan
import androidx.compose.ui.text.font.FontWeight
import androidx.core.graphics.withSave
import io.hibihako.app.rendering.font.AppTypeface
import io.hibihako.app.rendering.font.forEachFallbackRange
import io.hibihako.app.rendering.font.forWeight
import kotlin.math.ceil

// Use the same font runs for measuring, ellipsizing and drawing the card.
internal class CardText(
    text: String,
    fonts: AppTypeface?,
    color: Int,
    size: Float,
    medium: Boolean = false,
    maxWidth: Float? = null,
) {
    private val weight = if (medium) FontWeight.Medium else FontWeight.Normal
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = fonts?.primary?.forWeight(weight)
            ?: Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
    }
    val value: CharSequence

    init {
        var styled: CharSequence = text
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && fonts?.fallback != null) {
            val fallback = fonts.fallback.face.forWeight(weight)
            fonts.fallback.primaryGlyphs.forEachFallbackRange(text) { start, end ->
                if (start == 0 && end == text.length) {
                    paint.typeface = fallback
                } else {
                    val spans = styled as? SpannableString ?: SpannableString(text)
                    spans.setSpan(TypefaceSpan(fallback), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    styled = spans
                }
            }
        }
        value = if (maxWidth == null) styled else TextUtils.ellipsize(styled, paint, maxWidth, TextUtils.TruncateAt.END)
    }

    val width get() = if (value is String) paint.measureText(value) else Layout.getDesiredWidth(value, paint)
    val line: StaticLayout by lazy(LazyThreadSafetyMode.NONE) {
        StaticLayout.Builder.obtain(value, 0, value.length, paint, ceil(width).toInt().coerceAtLeast(1))
            .setIncludePad(false)
            .setMaxLines(1)
            .build()
    }

    fun draw(canvas: Canvas, x: Float, baseline: Float) {
        if (value is Spanned) canvas.withSave {
            translate(x - line.getLineLeft(0), baseline - line.getLineBaseline(0))
            line.draw(this)
        } else {
            canvas.drawText(value.toString(), x, baseline, paint)
        }
    }

    fun drawCentered(canvas: Canvas, x: Float, centerY: Float) {
        draw(canvas, x - width / 2, centerY - (paint.ascent() + paint.descent()) / 2)
    }
}

internal fun CharSequence.inkBounds(paint: TextPaint): Rect {
    val value = toString()
    val bounds = Rect()
    paint.getTextBounds(value, 0, value.length, bounds)
    if (this is Spanned) {
        val copy = TextPaint(paint)
        val extra = Rect()
        for (span in getSpans(0, length, TypefaceSpan::class.java)) {
            span.updateMeasureState(copy)
            copy.getTextBounds(value, getSpanStart(span), getSpanEnd(span), extra)
            bounds.union(extra)
        }
    }
    return bounds
}
