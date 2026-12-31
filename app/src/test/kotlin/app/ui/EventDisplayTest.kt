package io.hibihako.app.ui

import io.hibihako.app.data.AnniversaryStyle
import io.hibihako.app.data.Appearance
import io.hibihako.app.data.ArrowDirection
import io.hibihako.app.data.EventOrder
import io.hibihako.app.data.StoredAnniversary
import io.hibihako.app.data.TagEntity
import io.hibihako.app.rendering.card.CountdownShape
import io.hibihako.app.rendering.card.countdownArrow
import io.hibihako.app.ui.state.AnniversaryCardData
import io.hibihako.app.ui.state.activeTagFilter
import io.hibihako.app.ui.state.filterAnniversaryCards
import io.hibihako.app.ui.state.sortedByDate
import io.hibihako.app.ui.state.toCardData
import io.hibihako.app.ui.state.untaggedFilterId
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventDisplayTest {
    private val date = LocalDate.of(2026, 1, 1)
    private val records = listOf(
        AnniversaryCardData(1, "Trip A", date, "Travel", tagId = 7),
        AnniversaryCardData(2, "Trip B", date.plusDays(1), "Travel", tagId = 7),
        AnniversaryCardData(3, "Trip C", date, "Travel", tagId = 7),
        AnniversaryCardData(4, "Trip D", date.minusDays(1), null),
        AnniversaryCardData(5, "Flight", date.plusDays(2), "Travel", tagId = 7),
    )

    @Test
    fun storedRecordKeepsCalendarDateAndCardOptions() {
        val leapDay = LocalDate.of(2024, 2, 29)
        val style = AnniversaryStyle(roundedCountdown = true, showBrand = false)
        val row = StoredAnniversary(9, "Trip", leapDay.toEpochDay(), "Travel", 7, -123, true, "Note", style)
        val card = row.toCardData()
        assertEquals(AnniversaryCardData(9, "Trip", leapDay, "Travel", 7, -123, true, "Note", style), card)
        assertEquals(1L, card.daysFrom(leapDay.minusDays(1)))
        assertEquals(0L, card.daysFrom(leapDay))
        assertEquals(-1L, card.daysFrom(leapDay.plusDays(1)))
    }

    @Test
    fun missingTagsFallBackToAllWhileUntaggedRemainsSelectable() {
        val tags = listOf(TagEntity("Travel", 7))
        assertEquals(7L, activeTagFilter(7, tags))
        assertNull(activeTagFilter(8, tags))
        assertNull(activeTagFilter(7, emptyList()))
        assertNull(activeTagFilter(null, tags))
        assertEquals(untaggedFilterId, activeTagFilter(untaggedFilterId, emptyList()))
    }

    @Test
    fun latestFirstIsListedFirstAndBothOrdersKeepSameDayEventsStable() {
        assertEquals(EventOrder.LatestFirst, EventOrder.entries.first())
        assertEquals(listOf(5L, 2L, 1L, 3L, 4L), records.sortedByDate(EventOrder.LatestFirst).map { it.id })
        assertEquals(listOf(4L, 1L, 3L, 2L, 5L), records.sortedByDate(EventOrder.EarliestFirst).map { it.id })
    }

    @Test
    fun searchAndTagFiltersKeepDateOrder() {
        fun filtered(order: EventOrder) =
            filterAnniversaryCards(records.sortedByDate(order), 7, "trip").map { it.id }

        assertEquals(listOf(2L, 1L, 3L), filtered(EventOrder.LatestFirst))
        assertEquals(listOf(1L, 3L, 2L), filtered(EventOrder.EarliestFirst))
    }

    @Test
    fun translatedFilterLabelsNeverShadowUserTags() {
        val cards = listOf(
            AnniversaryCardData(1, "A", date, "Untagged", tagId = 5),
            AnniversaryCardData(2, "B", date, "全部", tagId = 8),
            AnniversaryCardData(3, "C", date, null),
        )
        assertEquals(cards, filterAnniversaryCards(cards, null, ""))
        assertEquals(listOf(cards[0]), filterAnniversaryCards(cards, 5, ""))
        assertEquals(listOf(cards[1]), filterAnniversaryCards(cards, 8, ""))
        assertEquals(listOf(cards[2]), filterAnniversaryCards(cards, untaggedFilterId, ""))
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
