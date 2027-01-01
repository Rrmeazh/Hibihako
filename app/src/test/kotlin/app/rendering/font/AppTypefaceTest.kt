package io.hibihako.app.rendering.font

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.BitSet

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

    @Test
    fun fallbackUsesUtf16RangesWithoutSplittingCombiningMarksOrSupplementaryLetters() {
        val primary = BitSet().apply {
            set('A'.code)
            set('0'.code, '9'.code + 1)
        }
        val ranges = mutableListOf<Pair<Int, Int>>()
        primary.forEachFallbackRange("A\u0301中文64𠮷語") { start, end -> ranges.add(start to end) }
        assertEquals(listOf(2 to 4, 6 to 9), ranges)
    }

    @Test
    fun primaryAndFallbackKeepIndependentBaseWeightsForEveryRole() {
        for ((role, expected) in listOf(
            FontWeight.Normal to (600 to 400),
            FontWeight.Medium to (700 to 500),
            FontWeight.SemiBold to (800 to 600),
        )) {
            assertEquals(expected, appFontWeight(600, role) to appFontWeight(400, role))
        }
    }
}
