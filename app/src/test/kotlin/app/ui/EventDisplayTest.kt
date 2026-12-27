package io.hibihako.app.ui

import io.hibihako.app.data.Appearance
import io.hibihako.app.data.ArrowDirection
import io.hibihako.app.data.EventOrder
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventDisplayTest {
    private val date = LocalDate.of(2026, 1, 1)
    private val records = listOf(
        AnniversaryCardData(1, "Trip A", date, "Travel"),
        AnniversaryCardData(2, "Trip B", date.plusDays(1), "Travel"),
        AnniversaryCardData(3, "Trip C", date, "Travel"),
        AnniversaryCardData(4, "Trip D", date.minusDays(1), null),
        AnniversaryCardData(5, "Flight", date.plusDays(2), "Travel"),
    )

    @Test
    fun latestFirstIsListedFirstAndBothOrdersKeepSameDayEventsStable() {
        assertEquals(EventOrder.LatestFirst, EventOrder.entries.first())
        assertEquals(listOf(5L, 2L, 1L, 3L, 4L), records.sortedByDate(EventOrder.LatestFirst).map { it.id })
        assertEquals(listOf(4L, 1L, 3L, 2L, 5L), records.sortedByDate(EventOrder.EarliestFirst).map { it.id })
    }

    @Test
    fun searchAndTagFiltersKeepDateOrder() {
        fun filtered(order: EventOrder) =
            filterAnniversaryCards(records.sortedByDate(order), "Travel", "Untagged", "trip").map { it.id }

        assertEquals(listOf(2L, 1L, 3L), filtered(EventOrder.LatestFirst))
        assertEquals(listOf(1L, 3L, 2L), filtered(EventOrder.EarliestFirst))
    }

    @Test
    fun reversingArrowsSwapsPastAndFutureAndLeavesTodayWithoutAnArrow() {
        val default = Appearance().futureArrow
        assertEquals(ArrowDirection.Left, countdownArrow(-1, default))
        assertEquals(ArrowDirection.Right, countdownArrow(1, default))
        assertEquals(ArrowDirection.Right, countdownArrow(-1, ArrowDirection.Left))
        assertEquals(ArrowDirection.Left, countdownArrow(1, ArrowDirection.Left))
        for (direction in ArrowDirection.entries) {
            assertNull(countdownArrow(0, direction))
            assertEquals(0f, CountdownShape(direction, rounded = true).inset(100f, 20f))
        }
    }
}
