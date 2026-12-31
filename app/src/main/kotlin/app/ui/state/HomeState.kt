package io.hibihako.app.ui.state

import io.hibihako.app.data.database.TagEntity
import io.hibihako.app.data.preferences.EventOrder
import java.io.Serializable
import java.time.YearMonth

internal data class CalendarSelection(val month: YearMonth, val day: Int? = null) : Serializable

// null selects all events. Stored tags have positive IDs.
internal const val untaggedFilterId = 0L

internal fun activeTagFilter(selectedTagId: Long?, tags: List<TagEntity>): Long? =
    selectedTagId?.takeIf { id -> id == untaggedFilterId || tags.any { it.id == id } }

internal fun filterAnniversaryCards(
    records: List<AnniversaryCardData>,
    selectedTagId: Long?,
    keyword: String,
): List<AnniversaryCardData> = records.filter { record ->
    (selectedTagId == null || (record.tagId ?: untaggedFilterId) == selectedTagId) &&
        record.name.contains(keyword, ignoreCase = true)
}

// Stable date sorting preserves the database's ID order for events on the same day.
internal fun List<AnniversaryCardData>.sortedByDate(order: EventOrder) = when (order) {
    EventOrder.LatestFirst -> sortedByDescending { it.date }
    EventOrder.EarliestFirst -> sortedBy { it.date }
}
