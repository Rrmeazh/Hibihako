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

/** All dimensions use the same coordinate system as the measured text. */
internal class AnniversaryCardLayout(
    mode: CardMode,
    side: Float,
    titleHeight: Float,
    dateHeight: Float,
    tagHeight: Float,
    brandHeight: Float,
) {
    private val gapCount = 2 * squareEdgeGaps + 2 * mode.panelGap +
        (if (tagHeight > 0) 1 else 0) + (if (brandHeight > 0) 1 else 0)
    private val remaining = side - titleHeight - dateHeight - tagHeight - brandHeight

    val panelHeight = minOf(
        side * panelMaxHeightFraction,
        remaining * panelHeightWeight / (panelHeightWeight + gapCount),
    )
    private val gap = (remaining - panelHeight) / gapCount
    val titleTop = squareEdgeGaps * gap
    val panelTop = titleTop + titleHeight + mode.panelGap * gap
    val dateTop = panelTop + panelHeight + mode.panelGap * gap
    val tagTop = dateTop + dateHeight + gap

    // Shift the brand towards the bottom, especially when the date is the only footer row.
    val brandTop = side - brandHeight - gap * (if (tagHeight > 0) brandBottomGaps else brandBottomGapsWithoutTag)
}
