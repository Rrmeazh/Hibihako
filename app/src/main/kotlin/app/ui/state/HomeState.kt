package io.hibihako.app.ui.state

import io.hibihako.app.data.database.TagEntity
import io.hibihako.app.data.preferences.EventOrder
import java.io.Serializable
import java.time.YearMonth

internal data class CalendarSelection(val month: YearMonth, val day: Int? = null) : Serializable

// An empty selection shows all events. Stored tags have positive IDs.
internal const val untaggedFilterId = 0L

internal fun activeTagFilter(selectedTagIds: Set<Long>, tags: List<TagEntity>): Set<Long> {
    if (selectedTagIds.isEmpty()) return emptySet()
    return selectedTagIds.intersect(tags.mapTo(mutableSetOf(untaggedFilterId)) { it.id })
}

internal fun Set<Long>.toggleTag(id: Long): Set<Long> = if (id in this) this - id else this + id

internal fun filterAnniversaryCards(
    records: List<AnniversaryCardData>,
    selectedTagIds: Set<Long>,
    keyword: String,
): List<AnniversaryCardData> = records.filter { record ->
    (selectedTagIds.isEmpty() || (record.tagId ?: untaggedFilterId) in selectedTagIds) &&
        record.name.contains(keyword, ignoreCase = true)
}

// Stable date sorting preserves the database's ID order for events on the same day.
internal fun List<AnniversaryCardData>.sortedByDate(order: EventOrder) = when (order) {
    EventOrder.LatestFirst -> sortedByDescending { it.date }
    EventOrder.EarliestFirst -> sortedBy { it.date }
}
