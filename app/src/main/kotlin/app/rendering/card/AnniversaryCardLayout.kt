package io.hibihako.app.rendering.card

/** All dimensions use the same coordinate system as the measured text. */
internal class AnniversaryCardLayout(
    spacing: CardSpacing,
    side: Float,
    titleHeight: Float,
    dateHeight: Float,
    tagHeight: Float,
    brandHeight: Float,
) {
    private val gapCount = 2 * spacing.edgeGaps + 2 * spacing.panelGap +
        (if (tagHeight > 0) 1 else 0) + (if (brandHeight > 0) 1 else 0)
    private val remaining = side - titleHeight - dateHeight - tagHeight - brandHeight

    val panelHeight = minOf(
        side * spacing.panelMaxHeightFraction,
        remaining * spacing.panelHeightWeight / (spacing.panelHeightWeight + gapCount),
    )
    private val gap = (remaining - panelHeight) / gapCount
    val titleTop = spacing.edgeGaps * gap
    val panelTop = titleTop + titleHeight + spacing.panelGap * gap
    val dateTop = panelTop + panelHeight + spacing.panelGap * gap
    val tagTop = dateTop + dateHeight + gap

    // Shift the brand towards the bottom, especially when the date is the only footer row.
    private val bottomGaps = if (tagHeight > 0) spacing.brandBottomGaps else spacing.brandBottomGapsWithoutTag
    val brandTop = side - brandHeight - gap * bottomGaps
}
