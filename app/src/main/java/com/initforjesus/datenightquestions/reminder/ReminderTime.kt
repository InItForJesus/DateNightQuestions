package com.initforjesus.datenightquestions.reminder

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/**
 * The next time on [day] at [minuteOfDay] that is strictly after [now], in [now]'s time zone.
 * Daylight saving changes are handled by the time zone rules.
 */
fun nextReminderTime(now: ZonedDateTime, day: DayOfWeek, minuteOfDay: Int): ZonedDateTime {
    val time = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
    val thisWeek = now.with(TemporalAdjusters.nextOrSame(day)).with(time)
    return if (thisWeek.isAfter(now)) thisWeek else thisWeek.plusWeeks(1).with(time)
}
