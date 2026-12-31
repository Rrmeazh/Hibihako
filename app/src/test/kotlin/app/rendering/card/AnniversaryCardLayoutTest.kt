package io.hibihako.app.rendering.card

import io.hibihako.app.ui.CardMode
import io.hibihako.app.ui.compactPanelGap
import io.hibihako.app.ui.compactTagPaddingFraction
import io.hibihako.app.ui.squareEdgeGaps
import io.hibihako.app.ui.standardCountdownScale
import io.hibihako.app.ui.standardMarginScale
import io.hibihako.app.ui.standardPanelGapScale
import io.hibihako.app.ui.standardTagPaddingFraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnniversaryCardLayoutTest {
    @Test
    fun onlyOverflowingCompactLinesScroll() {
        for (mode in CardMode.entries) {
            assertFalse(mode.needsMarquee(99, 100f))
            assertFalse(mode.needsMarquee(100, 100f))
            assertEquals(1f, mode.dateScale(100, 100f), 0f)
        }
        assertTrue(CardMode.Compact.needsMarquee(125, 100f))
        assertEquals(1f, CardMode.Compact.dateScale(125, 100f), 0f)
        assertFalse(CardMode.Standard.needsMarquee(125, 100f))
        assertEquals(0.8f, CardMode.Standard.dateScale(125, 100f), 1e-6f)
    }

    @Test
    fun eachModeKeepsItsOwnPaddingAndCountdownScale() {
        val compact = CardMode.Compact
        val standard = CardMode.Standard
        assertEquals(standardMarginScale, standard.marginFraction / compact.marginFraction, 1e-9)
        assertEquals(compactTagPaddingFraction, compact.tagPaddingFraction, 1e-9)
        assertEquals(standardTagPaddingFraction, standard.tagPaddingFraction, 1e-9)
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
