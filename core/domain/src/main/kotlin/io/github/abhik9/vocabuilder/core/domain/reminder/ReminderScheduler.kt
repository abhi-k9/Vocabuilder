package io.github.abhik9.vocabuilder.core.domain.reminder

import java.time.LocalTime
import java.time.ZonedDateTime

/** Schedules the daily reminder to study. */
interface ReminderScheduler {
    /** Sets the reminder for the next [time] of day, replacing any set before. */
    fun schedule(time: LocalTime)

    fun cancel()
}

/**
 * Returns today's occurrence of [time] if it is still ahead of [now], or tomorrow's otherwise.
 * ZonedDateTime shifts a time in a daylight-saving gap forward by the length of the gap.
 */
fun nextReminderAt(now: ZonedDateTime, time: LocalTime): ZonedDateTime {
    val today = ZonedDateTime.of(now.toLocalDate(), time, now.zone)
    return if (today.isAfter(now)) today else ZonedDateTime.of(now.toLocalDate().plusDays(1), time, now.zone)
}
