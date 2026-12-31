package io.hibihako.app.rendering.card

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
    fun panelUsesTheSameGapAboveAndBelowWithOrWithoutFooterRows() {
        for (gaps in listOf(1f, 2f)) {
            val spacing = CardSpacing(
                edgeGaps = 2f, panelGap = gaps, panelHeightWeight = 8f, panelMaxHeightFraction = 0.4f,
                brandBottomGaps = 1.5f, brandBottomGapsWithoutTag = 1.25f,
            )
            for (tag in listOf(0f, 80f)) for (brand in listOf(0f, 72f)) {
                val layout = AnniversaryCardLayout(spacing, 1080f, 120f, 54f, tag, brand)
                val gap = layout.titleTop / spacing.edgeGaps
                assertEquals(gap * gaps, layout.panelTop - layout.titleTop - 120f, 0.001f)
                assertEquals(gap * gaps, layout.dateTop - layout.panelTop - layout.panelHeight, 0.001f)
                val bottomGaps = if (tag > 0f) spacing.brandBottomGaps else spacing.brandBottomGapsWithoutTag
                assertEquals(1080f - brand - gap * bottomGaps, layout.brandTop, 0.001f)
            }
        }
    }

    @Test
    fun cardFontsOnlyShrinkWhenMeasuredRowsCrowdTheCountdown() {
        val fonts = CardFontSizes(24f, 18f, 14f, 16)
        assertEquals(fonts, fonts.fitHeight(available = 192f, measured = 144f))
        assertEquals(fonts, fonts.fitHeight(available = 264f, measured = 144f))
        val large = CardFontSizes(32f, 24f, 22f)
        val fitted = large.fitHeight(available = 78f, measured = 110f)
        assertEquals(78f, 110f * fitted.title / large.title, 1e-4f)
        assertEquals(fitted.title / large.title, fitted.date / large.date, 1e-6f)
        assertEquals(fitted.title / large.title, fitted.tag / large.tag, 1e-6f)
    }
}
