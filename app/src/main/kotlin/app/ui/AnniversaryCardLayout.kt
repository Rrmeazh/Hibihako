package io.hibihako.app.ui

internal enum class CardMode { Compact, Standard }

/** All dimensions use the same coordinate system as the measured text. */
internal class AnniversaryCardLayout(
    mode: CardMode,
    side: Float,
    titleHeight: Float,
    dateHeight: Float,
    tagHeight: Float,
    brandHeight: Float,
) {
    private val panelGap = if (mode == CardMode.Compact) compactPanelGap else standardPanelGap
    private val gapCount = 2 * squareEdgeGaps + 2 * panelGap +
        (if (tagHeight > 0) 1 else 0) + (if (brandHeight > 0) 1 else 0)
    private val remaining = side - titleHeight - dateHeight - tagHeight - brandHeight

    val panelHeight = minOf(
        side * panelMaxHeightFraction,
        remaining * panelHeightWeight / (panelHeightWeight + gapCount),
    )
    private val gap = (remaining - panelHeight) / gapCount
    val titleTop = squareEdgeGaps * gap
    val panelTop = titleTop + titleHeight + panelGap * gap
    val dateTop = panelTop + panelHeight + panelGap * gap
    val tagTop = dateTop + dateHeight + gap

    // Shift the brand towards the bottom, especially when the date is the only footer row.
    val brandTop = side - brandHeight - gap * (if (tagHeight > 0) brandBottomGaps else brandBottomGapsWithoutTag)
}
