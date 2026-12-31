package io.hibihako.app.ui.state

import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.database.StoredAnniversary
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal data class AnniversaryCardData(
    val id: Long,
    val name: String,
    val date: LocalDate,
    val tag: String?,
    val tagId: Long? = null,
    val backgroundColor: Int? = null,
    val hasBackgroundPhoto: Boolean = false,
    val note: String = "",
    val style: AnniversaryStyle = AnniversaryStyle(),
) {
    fun daysFrom(today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)
}

internal fun StoredAnniversary.toCardData() = AnniversaryCardData(
    id, name, LocalDate.ofEpochDay(epochDay), tag, tagId, backgroundColor, hasBackgroundPhoto, note, style,
)
