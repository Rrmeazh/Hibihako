package io.hibihako.app.ui.layout

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutTest {
    @Test
    fun squaresSwitchColumnsAtTheAvailableWidthThresholds() {
        fun checkWidth(width: Int, columns: Int, padding: Float) {
            val layout = HomeLayout(width.dp, squares = true)
            assertEquals(columns, layout.columns)
            assertEquals(padding.dp, layout.sidePadding)
        }
        checkWidth(320, 2, 24f)
        checkWidth(563, 2, 61.5f)
        checkWidth(564, 3, 24f)
        checkWidth(739, 3, 36.5f)
        checkWidth(740, 4, 24f)
        checkWidth(1138, 4, 123f)
    }

    @Test
    fun listAndCalendarKeepTwoColumnsAlignedWithFourSquares() {
        assertEquals(1, HomeLayout(739.dp, squares = false).columns)
        for (width in listOf(740.dp, 800.dp, 1138.dp)) {
            val list = HomeLayout(width, squares = false)
            assertEquals(2, list.columns)
            assertEquals(list.sidePadding, HomeLayout(width, squares = true).sidePadding)
        }
    }
}
