package io.hibihako.app.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class TypographyTest {
    @Test
    fun listAndSquareUseTheSameBaseSizes() {
        val name = baseTypography.eventNameStyle
        val date = baseTypography.eventDateStyle
        assertEquals(24.sp, name.lineHeight)
        assertEquals(18.sp, date.lineHeight)
        assertEquals(name.fontSize.value.toDouble(), CardMode.Compact.titleFraction * 180, 1e-6)
        assertEquals(date.fontSize.value.toDouble(), CardMode.Compact.dateFraction * 180, 1e-6)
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
