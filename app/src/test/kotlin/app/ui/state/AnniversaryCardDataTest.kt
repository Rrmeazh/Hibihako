package io.hibihako.app.ui.state

import io.hibihako.app.data.database.AnniversaryStyle
import io.hibihako.app.data.database.StoredAnniversary
import java.time.LocalDate
import org.junit.Assert.assertEquals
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
}
