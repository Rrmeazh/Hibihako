package io.hibihako.app.rendering.card

import kotlin.math.roundToInt

internal enum class CardMode {
    Compact, Standard;

    fun needsMarquee(lineWidth: Int, available: Float) = this == Compact && lineWidth > available

    fun dateScale(lineWidth: Int, available: Float) =
        if (this == Standard && lineWidth > available) available / lineWidth else 1f
}

internal class CardSpacing(
    val edgeGaps: Float,
    val panelGap: Float,
    val panelHeightWeight: Float,
    val panelMaxHeightFraction: Float,
    val brandBottomGaps: Float,
    val brandBottomGapsWithoutTag: Float,
)

internal class CardDimensions(
    val mode: CardMode,
    val spacing: CardSpacing,
    val marginFraction: Double,
    val tagPaddingFraction: Double,
    val tagWidthFraction: Float,
    val tagHeightScale: Float,
    val reminderDotScale: Float,
    val countdownScale: Double,
    val countdownSideFraction: Double,
    val countdownHeightFraction: Double,
    val countdownLabelScale: Float,
    val countdownInsetFraction: Float,
    val brandTextFraction: Float,
    val brandIconGapScale: Float,
    val iconCornerFraction: Float,
)

internal data class CardFontSizes(val title: Float, val date: Float, val tag: Float, val direction: Int = 0) {
    // Leave room for the countdown and gaps on narrow screens with large system fonts.
    fun fitHeight(available: Float, measured: Float): CardFontSizes {
        if (measured <= available) return this
        val fit = available / measured
        return CardFontSizes(title * fit, date * fit, tag * fit, (direction * fit).roundToInt())
    }
}
