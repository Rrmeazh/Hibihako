package io.hibihako.app.ui.screens.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnniversaryCalendarTest {
    private fun dots(years: Int, width: Dp = 27.dp) = buildList {
        layoutYearDots(width, years) { index, x, y -> add(Triple(index, x, y)) }
    }

    @Test
    fun oneAndTwoRowsShareTheSameCenter() {
        assertTrue(dots(0).isEmpty())
        assertEquals(listOf((-5).dp, 5.dp), dots(2).map { it.second })
        assertEquals(listOf(0.dp), dots(2).map { it.third }.distinct())
        assertEquals(listOf((-4.5).dp, 4.5.dp), dots(4).map { it.third }.distinct())
        assertEquals(0.dp, dots(4).last().second)
    }

    @Test
    fun lastDotBecomesAnEllipsisOnlyOnOverflow() {
        assertEquals((0..5).toList(), dots(6).map { it.first })
        assertEquals(listOf(0, 1, 2, 3, 4, null), dots(7).map { it.first })
        assertEquals(listOf(0, 1, 2, null), dots(7, 26.dp).map { it.first })
        assertEquals((0..6).toList(), dots(7, 37.dp).map { it.first })
    }
}
