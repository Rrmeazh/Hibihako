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
    // Two gaps at each edge. Compact cards leave extra space around the countdown.
    private val panelGap = if (mode == CardMode.Compact) 2f else 1f
    private val gapCount = 4 + 2 * panelGap + (if (tagHeight > 0) 1 else 0) + (if (brandHeight > 0) 1 else 0)
    private val remaining = side - titleHeight - dateHeight - tagHeight - brandHeight

    // Give the panel eight shares of the free space. Beyond 40% of the side, grow the gaps instead.
    val panelHeight = minOf(side * 0.4f, remaining * 8 / (8 + gapCount))
    private val gap = (remaining - panelHeight) / gapCount
    val titleTop = 2 * gap
    val panelTop = titleTop + titleHeight + panelGap * gap
    val dateTop = panelTop + panelHeight + panelGap * gap
    val tagTop = dateTop + dateHeight + gap

    // Shift the brand towards the bottom, especially when the date is the only footer row.
    val brandTop = side - brandHeight - gap * (if (tagHeight > 0) 1.5f else 1.25f)
}
