package io.hibihako.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AnniversaryCardLayoutTest {
    @Test
    fun standardScalesTextAndTagAsPairs() {
        val compact = CardMode.Compact
        val standard = CardMode.Standard
        assertEquals(standardMarginScale, standard.marginFraction / compact.marginFraction, 1e-9)
        assertEquals(standardTextScale, standard.titleFraction / compact.titleFraction, 1e-9)
        assertEquals(standardTextScale, standard.dateFraction / compact.dateFraction, 1e-9)
        assertEquals(standardTagScale, standard.tagFraction / compact.tagFraction, 1e-9)
        assertEquals(standardTagScale, standard.tagPaddingFraction / compact.tagPaddingFraction, 1e-9)
        assertEquals(standardCountdownScale, standard.countdownScale / compact.countdownScale, 1e-9)
    }

    @Test
    fun panelUsesTheSameGapAboveAndBelowWithOrWithoutFooterRows() {
        for (mode in CardMode.entries) {
            val gaps = if (mode == CardMode.Compact) compactPanelGap else compactPanelGap * standardPanelGapScale
            for (tag in listOf(0f, 80f)) for (brand in listOf(0f, 72f)) {
                val layout = AnniversaryCardLayout(mode, 1080f, 120f, 54f, tag, brand)
                val gap = layout.titleTop / squareEdgeGaps
                assertEquals(gap * gaps, layout.panelTop - layout.titleTop - 120f, 0.001f)
                assertEquals(gap * gaps, layout.dateTop - layout.panelTop - layout.panelHeight, 0.001f)
            }
        }
    }
}
