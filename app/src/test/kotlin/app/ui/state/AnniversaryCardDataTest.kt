package io.hibihako.app.ui.state

import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.database.StoredAnniversary
import io.hibihako.app.data.reminder.ReminderSettings
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnniversaryCardDataTest {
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
    fun editingUsesTheStoredRulesAndLastDeliveryDate() {
        val reminder = ReminderSettings(enabled = true, customEnabled = true, customDays = listOf(-7, 0, 1145))
        val row = StoredAnniversary(1, "Trip", 100, null, null, null, false, "", AnniversaryStyle(), reminder, 93L)
        val card = row.toCardData()
        assertEquals(reminder, card.reminder)
        assertEquals(93L, card.lastReminderDay)
    }

    @Test
    fun reminderDotRequiresAnotherDelivery() {
        val today = LocalDate.of(2027, 1, 2)
        val reminder = ReminderSettings(enabled = true, customEnabled = true, customDays = listOf(0))
        val card = AnniversaryCardData(1, "Trip", today, "Travel", reminder = reminder)
        assertTrue(card.hasUpcomingReminder(today))
        assertFalse(card.copy(reminder = reminder.copy(enabled = false)).hasUpcomingReminder(today))
        assertFalse(card.hasUpcomingReminder(today.plusDays(1)))

        val sent = card.copy(lastReminderDay = today.toEpochDay())
        assertFalse(sent.hasUpcomingReminder(today))
        assertTrue(sent.copy(reminder = reminder.copy(yearly = true)).hasUpcomingReminder(today))
    }
}
