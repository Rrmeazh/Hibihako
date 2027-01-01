package io.hibihako.app.data.reminder

import androidx.room.ColumnInfo
import androidx.room.TypeConverter
import java.io.Serializable
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

internal data class ReminderSettings(
    @ColumnInfo(name = "reminderEnabled", defaultValue = "0") val enabled: Boolean = false,
    @ColumnInfo(name = "reminderYearly", defaultValue = "0") val yearly: Boolean = false,
    @ColumnInfo(name = "reminderMilestones", defaultValue = "0") val milestones: Boolean = false,
    @ColumnInfo(name = "reminderCustom", defaultValue = "0") val customEnabled: Boolean = false,
    @ColumnInfo(name = "reminderDays", defaultValue = "''") val customDays: List<Int> = emptyList(),
    @ColumnInfo(name = "reminderMinute", defaultValue = "540") val minuteOfDay: Int = 9 * 60,
) : Serializable {
    fun valid() = minuteOfDay in 0 until 24 * 60 &&
        (!enabled || ((yearly || milestones || customEnabled) && (!customEnabled || customDays.isNotEmpty())))
}

private val separators = Regex("""[,，\s　]+""")

// An invalid entry must not silently drop one of the requested reminders.
internal fun parseReminderDays(input: String): List<Int>? =
    input.split(separators).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: return null }.distinct().sorted()

internal class ReminderDaysConverter {
    @TypeConverter fun encode(days: List<Int>) = days.joinToString(",")
    @TypeConverter fun decode(value: String) = requireNotNull(parseReminderDays(value))
}

// The event date is day zero. Include today's overdue reminder but never replay earlier dates.
internal fun ReminderSettings.nextDate(
    event: LocalDate,
    today: LocalDate,
    lastSentDay: Long? = null,
): LocalDate? {
    if (!enabled) return null
    val from = if (lastSentDay == today.toEpochDay()) today.plusDays(1) else today
    val elapsed = ChronoUnit.DAYS.between(event, from)
    var next: LocalDate? = null
    if (yearly) {
        val anniversary = MonthDay.from(event)
        var year = maxOf(event.year + 1, from.year)
        // atYear() alone would map February 29 to February 28 in a common year.
        while (year <= LocalDate.MAX.year) {
            if (anniversary.isValidYear(year) && anniversary.atYear(year) >= from) {
                next = anniversary.atYear(year)
                break
            }
            year++
        }
    }
    fun consider(offset: Long) {
        val day = event.toEpochDay() + offset
        if (day in from.toEpochDay()..LocalDate.MAX.toEpochDay()) {
            val candidate = LocalDate.ofEpochDay(day)
            if (next?.let { candidate < it } != false) next = candidate
        }
    }
    if (milestones) consider(((elapsed.coerceAtLeast(1) + 99) / 100) * 100)
    if (customEnabled) customDays.forEach { consider(it.toLong()) }
    return next
}

internal fun ReminderSettings.atTime(date: LocalDate, zone: ZoneId): ZonedDateTime =
    date.atTime(minuteOfDay / 60, minuteOfDay % 60).atZone(zone)
