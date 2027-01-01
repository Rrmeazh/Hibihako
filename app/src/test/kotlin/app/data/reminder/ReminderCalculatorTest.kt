package io.hibihako.app.data.reminder

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderCalculatorTest {
    private val start = LocalDate.of(2024, 2, 29)
    private val yearly = ReminderSettings(enabled = true, yearly = true)
    private val hundreds = ReminderSettings(enabled = true, milestones = true)
    private val custom = ReminderSettings(enabled = true, customEnabled = true, customDays = listOf(-7, 0, 100, 1145))

    @Test
    fun anniversariesSkipTheEventAndAllNonLeapYears() {
        assertEquals(LocalDate.of(2028, 2, 29), yearly.nextDate(start, start))
        assertEquals(LocalDate.of(2104, 2, 29), yearly.nextDate(start, LocalDate.of(2100, 2, 28)))
        val regular = LocalDate.of(2021, 3, 1)
        assertEquals(regular.plusYears(1), yearly.nextDate(regular, regular.minusYears(2)))
        assertEquals(regular.plusYears(3), yearly.nextDate(regular, regular.plusYears(2).plusDays(1)))
    }

    @Test
    fun milestonesStartAtOneHundredAndIncludeTodayOnlyOnce() {
        assertEquals(start.plusDays(100), hundreds.nextDate(start, start.minusDays(100)))
        val today = start.plusDays(1000)
        assertEquals(today, hundreds.nextDate(start, today))
        assertEquals(start.plusDays(1100), hundreds.nextDate(start, today, today.toEpochDay()))
    }

    @Test
    fun signedOffsetsIncludeTodayAndExpireWithoutReplayingYesterday() {
        assertEquals(start.minusDays(7), custom.nextDate(start, start.minusDays(8)))
        assertEquals(start, custom.nextDate(start, start.minusDays(1)))
        assertEquals(start.plusDays(1145), custom.nextDate(start, start.plusDays(101)))
        val last = start.plusDays(1145)
        assertNull(custom.nextDate(start, last, last.toEpochDay()))
        assertNull(custom.nextDate(start, last.plusDays(1)))
        assertNull(custom.copy(enabled = false).nextDate(start, start))
    }

    @Test
    fun combinedRulesSelectOneDateAndAdvanceAllMatchesTogether() {
        val combined = custom.copy(yearly = true, milestones = true, customDays = listOf(100, 365, 520))
        val event = LocalDate.of(2025, 1, 2)
        for ((day, next) in listOf(100L to 200L, 365L to 400L, 500L to 520L)) {
            val date = event.plusDays(day)
            assertEquals(date, combined.nextDate(event, date))
            assertEquals(event.plusDays(next), combined.nextDate(event, date, date.toEpochDay()))
        }
    }

    @Test
    fun turningOffCustomDaysKeepsTheListButSkipsThoseDates() {
        val paused = custom.copy(yearly = true, customEnabled = false)
        assertEquals(LocalDate.of(2028, 2, 29), paused.nextDate(start, start.minusDays(7)))
        assertEquals(start, paused.copy(customEnabled = true).nextDate(start, start))
        assertNull(paused.copy(enabled = false).nextDate(start, start))
    }

    @Test
    fun normalizesDaysAndRejectsInvalidInput() {
        assertEquals(listOf(-7, 0, 1145), parseReminderDays(" 1145，0,   -7　0  "))
        assertNull(parseReminderDays("1, 2.5"))
        assertNull(parseReminderDays("2147483648"))
        assertFalse(custom.copy(customDays = emptyList()).valid())
        assertFalse(custom.copy(minuteOfDay = 1440).valid())
        assertFalse(ReminderSettings(enabled = true).valid())
        assertTrue(ReminderSettings().valid())
        val converter = ReminderDaysConverter()
        assertEquals(custom.customDays, converter.decode(converter.encode(custom.customDays)))
    }

    @Test
    fun usesLocalWallClockEvenAcrossDaylightSavingChanges() {
        val zone = ZoneId.of("America/New_York")
        val before = yearly.atTime(LocalDate.of(2026, 3, 7), zone)
        val after = yearly.atTime(LocalDate.of(2026, 3, 8), zone)
        assertEquals(9, after.hour)
        assertEquals(23, java.time.Duration.between(before, after).toHours())
    }
}
