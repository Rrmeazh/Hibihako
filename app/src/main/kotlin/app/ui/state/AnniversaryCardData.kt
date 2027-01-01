package io.hibihako.app.ui.state

import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.database.StoredAnniversary
import io.hibihako.app.data.reminder.ReminderSettings
import io.hibihako.app.data.reminder.nextDate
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
    val reminder: ReminderSettings = ReminderSettings(),
    val lastReminderDay: Long? = null,
) {
    fun daysFrom(today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)

    fun hasUpcomingReminder(today: LocalDate) = reminder.nextDate(date, today, lastReminderDay) != null
}

internal fun StoredAnniversary.toCardData() = AnniversaryCardData(
    id, name, LocalDate.ofEpochDay(epochDay), tag, tagId, backgroundColor, hasBackgroundPhoto, note, style,
    reminder, lastReminderDay,
)
