package io.hibihako.app.ui.components.pickers

import org.junit.Assert.assertEquals
import org.junit.Test

class DateWheelTest {
    @Test
    fun monthEndStaysCenteredWhenSwitchingToFebruary() {
        val january = DayWheelCycle(31)
        val lastDay = january.firstDayIndex + 30
        val leapFebruary = january.withDayCount(29, lastDay)
        assertEquals(29, leapFebruary.dayAt(lastDay))
        assertEquals(1, leapFebruary.dayAt(lastDay + 1))

        val february = leapFebruary.withDayCount(28, lastDay)
        assertEquals(28, february.dayAt(lastDay))
        assertEquals(28, february.withDayCount(31, lastDay).dayAt(lastDay))
    }

    @Test
    fun changingMonthPreservesAValidDayAfterScrollingBackwards() {
        val april = DayWheelCycle(30)
        val index = april.firstDayIndex - 35
        assertEquals(26, april.dayAt(index))
        assertEquals(26, april.withDayCount(31, index).dayAt(index))
    }
}
