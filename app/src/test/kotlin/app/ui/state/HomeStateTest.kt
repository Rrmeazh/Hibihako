package io.hibihako.app.ui.state

import io.hibihako.app.data.database.TagEntity
import io.hibihako.app.data.preferences.EventOrder
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeStateTest {
    private val date = LocalDate.of(2026, 1, 1)
    private val records = listOf(
        AnniversaryCardData(1, "Trip A", date, "Travel", tagId = 7),
        AnniversaryCardData(2, "Trip B", date.plusDays(1), "Travel", tagId = 7),
        AnniversaryCardData(3, "Trip C", date, "Travel", tagId = 7),
        AnniversaryCardData(4, "Trip D", date.minusDays(1), null),
        AnniversaryCardData(5, "Flight", date.plusDays(2), "Travel", tagId = 7),
    )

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
}
