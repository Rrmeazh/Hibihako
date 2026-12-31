package io.hibihako.app.rendering

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Test

class AppTypefaceTest {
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
