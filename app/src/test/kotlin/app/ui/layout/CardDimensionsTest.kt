package io.hibihako.app.ui.layout

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.hibihako.app.rendering.card.CardFontSizes
import io.hibihako.app.rendering.card.CardMode
import org.junit.Assert.assertEquals
import org.junit.Test

class CardDimensionsTest {
    @Test
    fun eachModeKeepsItsOwnPaddingAndCountdownScale() {
        val compact = CardMode.Compact.dimensions
        val standard = CardMode.Standard.dimensions
        assertEquals(CardMode.Compact, compact.mode)
        assertEquals(CardMode.Standard, standard.mode)
        assertEquals(2f, compact.spacing.panelGap, 0f)
        assertEquals(1f, standard.spacing.panelGap, 0f)
        assertEquals(0.4f, standard.spacing.panelMaxHeightFraction, 0f)
        assertEquals(1.35, standard.marginFraction / compact.marginFraction, 1e-9)
        assertEquals(0.05, compact.tagPaddingFraction, 1e-9)
        assertEquals(0.0325, standard.tagPaddingFraction, 1e-9)
        assertEquals(1.2, standard.countdownScale / compact.countdownScale, 1e-9)
    }

    @Test
    fun cardFontsFollowDisplayDensityAndFontScale() {
        with(Density(2.25f, fontScale = 1.2f)) {
            assertEquals(CardFontSizes(16.sp.toPx(), 12.sp.toPx(), 11.sp.toPx()), cardFontSizes(CardMode.Compact))
            assertEquals(
                CardFontSizes(24.sp.toPx(), 18.sp.toPx(), 14.sp.toPx(), 16.sp.roundToPx()),
                cardFontSizes(CardMode.Standard),
            )
        }
    }
}
