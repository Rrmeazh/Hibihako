package io.hibihako.app.ui

internal enum class CardMode(
    marginScale: Double = 1.0,
    val tagPaddingFraction: Double = compactTagPaddingFraction,
    val countdownScale: Double = 1.0,
    panelGapScale: Float = 1f,
) {
    Compact,
    Standard(standardMarginScale, standardTagPaddingFraction, standardCountdownScale, standardPanelGapScale);

    val marginFraction = compactMarginFraction * marginScale
    val panelGap = compactPanelGap * panelGapScale

    fun needsMarquee(lineWidth: Int, available: Float) = this == Compact && lineWidth > available

    fun dateScale(lineWidth: Int, available: Float) =
        if (this == Standard && lineWidth > available) available / lineWidth else 1f
}
