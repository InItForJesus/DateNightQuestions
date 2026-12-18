package com.initforjesus.datenightquestions.reminder

import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTimeTest {

    private val denver = ZoneId.of("America/Denver")
    private val sevenPm = 19 * 60

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, denver)

    @Test
    fun laterTheSameDay() {
        // Friday, December 18, 2026 at 9 AM.
        val next = nextReminderTime(at(2026, 12, 18, 9), DayOfWeek.FRIDAY, sevenPm)
        assertEquals(at(2026, 12, 18, 19), next)
    }

    @Test
    fun afterTodaysTimeGoesToNextWeek() {
        val next = nextReminderTime(at(2026, 12, 18, 19), DayOfWeek.FRIDAY, sevenPm)
        assertEquals(at(2026, 12, 25, 19), next)
    }

    @Test
    fun laterInTheWeek() {
        // Monday, December 14, 2026.
        val next = nextReminderTime(at(2026, 12, 14, 20), DayOfWeek.SATURDAY, 18 * 60 + 30)
        assertEquals(at(2026, 12, 19, 18, 30), next)
    }

    @Test
    fun keepsLocalTimeAcrossDaylightSaving() {
        // US clocks spring forward on Sunday, March 8, 2026.
        val next = nextReminderTime(at(2026, 3, 6, 20), DayOfWeek.FRIDAY, sevenPm)
        assertEquals(at(2026, 3, 13, 19), next)
        assertEquals(19, next.hour)
    }
}
