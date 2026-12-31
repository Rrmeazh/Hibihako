package io.hibihako.app.rendering.card

import io.hibihako.app.ui.CardMode
import io.hibihako.app.ui.brandBottomGaps
import io.hibihako.app.ui.brandBottomGapsWithoutTag
import io.hibihako.app.ui.panelHeightWeight
import io.hibihako.app.ui.panelMaxHeightFraction
import io.hibihako.app.ui.squareEdgeGaps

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
