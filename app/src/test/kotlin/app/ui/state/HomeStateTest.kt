package io.hibihako.app.ui.state

import io.hibihako.app.data.database.TagEntity
import io.hibihako.app.data.preferences.EventOrder
import java.time.LocalDate
import org.junit.Assert.assertEquals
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
        assertEquals(setOf(7L), activeTagFilter(setOf(7L, 8L), tags))
        assertEquals(emptySet<Long>(), activeTagFilter(setOf(8L), tags))
        assertEquals(emptySet<Long>(), activeTagFilter(setOf(7L), emptyList()))
        assertEquals(emptySet<Long>(), activeTagFilter(emptySet(), tags))
        assertEquals(setOf(untaggedFilterId), activeTagFilter(setOf(7L, untaggedFilterId), emptyList()))
    }

    @Test
    fun togglingTagsAddsAndRemovesIndividualFiltersAndClearingTheLastShowsAll() {
        val travel = emptySet<Long>().toggleTag(7)
        val both = travel.toggleTag(untaggedFilterId)
        assertEquals(setOf(7L), travel)
        assertEquals(setOf(7L, untaggedFilterId), both)
        assertEquals(travel, both.toggleTag(untaggedFilterId))
        assertEquals(records, filterAnniversaryCards(records, travel.toggleTag(7), ""))
    }

    @Test
    fun multipleTagsMatchEitherTagAndStillRespectSearchAndOrder() {
        val work = AnniversaryCardData(6, "Trip E", date, "Work", tagId = 8)
        val other = AnniversaryCardData(7, "Trip F", date, "Family", tagId = 9)
        val cards = listOf(work, other) + records
        assertEquals(
            listOf(6L, 1L, 2L, 3L),
            filterAnniversaryCards(cards, setOf(7L, 8L), "TRIP").map { it.id },
        )
        assertEquals(
            listOf(6L, 4L),
            filterAnniversaryCards(cards, setOf(8L, untaggedFilterId), "").map { it.id },
        )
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
            filterAnniversaryCards(records.sortedByDate(order), setOf(7L), "trip").map { it.id }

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
        assertEquals(cards, filterAnniversaryCards(cards, emptySet(), ""))
        assertEquals(listOf(cards[0]), filterAnniversaryCards(cards, setOf(5L), ""))
        assertEquals(listOf(cards[1]), filterAnniversaryCards(cards, setOf(8L), ""))
        assertEquals(listOf(cards[2]), filterAnniversaryCards(cards, setOf(untaggedFilterId), ""))
    }
}
