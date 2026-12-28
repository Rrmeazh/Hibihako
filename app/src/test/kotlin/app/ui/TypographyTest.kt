package io.hibihako.app.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class TypographyTest {
    @Test
    fun squareUsesListTextSizes() {
        val name = baseTypography.eventNameStyle
        val date = baseTypography.eventDateStyle
        assertEquals(24.sp, name.lineHeight)
        assertEquals(18.sp, date.lineHeight)
        val sizes = Density(1f).cardFontSizes(CardMode.Compact)
        assertEquals(name.fontSize.value, sizes.title, 0f)
        assertEquals(date.fontSize.value, sizes.date, 0f)
        assertEquals(11f, sizes.tag, 0f)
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

    @Test
    fun cardFontsOnlyShrinkWhenMeasuredRowsCrowdTheCountdown() {
        val fonts = Density(1f).cardFontSizes(CardMode.Standard)
        assertEquals(fonts, fonts.fitHeight(side = 320f, measured = 144f))
        assertEquals(fonts, fonts.fitHeight(side = 440f, measured = 144f))
        val large = CardFontSizes(32f, 24f, 22f)
        val fitted = large.fitHeight(side = 130f, measured = 110f)
        assertEquals(78f, 110f * fitted.title / large.title, 1e-4f)
        assertEquals(fitted.title / large.title, fitted.date / large.date, 1e-6f)
        assertEquals(fitted.title / large.title, fitted.tag / large.tag, 1e-6f)
    }

    @Test
    fun customFontPreservesItsBaseWeightAndEmphasis() {
        assertEquals(300, appFontWeight(300, FontWeight.Normal))
        assertEquals(500, appFontWeight(400, FontWeight.Medium))
        assertEquals(600, appFontWeight(400, FontWeight.SemiBold))
        assertEquals(700, appFontWeight(400, FontWeight.Bold))
    }

    @Test
    fun boldBaseStillAllowsEmphasisWithinAndroidWeightRange() {
        assertEquals(700, appFontWeight(700, FontWeight.Normal))
        assertEquals(800, appFontWeight(700, FontWeight.Medium))
        assertEquals(900, appFontWeight(700, FontWeight.SemiBold))
        assertEquals(1000, appFontWeight(800, FontWeight.Bold))
    }
}
