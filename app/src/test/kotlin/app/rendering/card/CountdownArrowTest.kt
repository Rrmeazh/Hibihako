package io.hibihako.app.rendering.card

import io.hibihako.app.data.preferences.Appearance
import io.hibihako.app.data.preferences.ArrowDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountdownArrowTest {
    @Test
    fun reversingArrowsSwapsPastAndFutureAndLeavesTodayWithoutAnArrow() {
        val default = Appearance().futureArrow
        assertEquals(ArrowDirection.Left, countdownArrow(-1, default))
        assertEquals(ArrowDirection.Right, countdownArrow(1, default))
        assertEquals(ArrowDirection.Right, countdownArrow(-1, ArrowDirection.Left))
        assertEquals(ArrowDirection.Left, countdownArrow(1, ArrowDirection.Left))
        for (direction in ArrowDirection.entries) {
            assertNull(countdownArrow(0, direction))
        }
    }

    @Test
    fun onlyArrowStripsReserveSpaceAndRespectBothLimits() {
        val strip = CountdownStrip(
            insetHeightFraction = 0.5f, insetWidthFraction = 0.1f,
            strokeFraction = 0.25f, depthFraction = 0.5f, cornerFraction = 0.15f,
        )
        assertEquals(0f, CountdownShape(null, rounded = false, strip).inset(100f, 20f), 0f)
        for (direction in ArrowDirection.entries) {
            assertEquals(0f, CountdownShape(direction, rounded = true, strip).inset(100f, 20f), 0f)
            val shape = CountdownShape(direction, rounded = false, strip)
            assertEquals(10f, shape.inset(200f, 20f), 0f)
            assertEquals(5f, shape.inset(50f, 20f), 0f)
        }
    }
}
