package com.nmp90.mysimplediary.reminders.impl.domain

import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** When the next reminder is. */
object Schedule {
    /** Always later than [now], so that switching it on never brings one at once. Null when it is off or has no days. */
    fun next(reminder: Reminder, now: Instant, zone: TimeZone): Instant? {
        if (!reminder.on || reminder.days.isEmpty()) return null
        val today = now.toLocalDateTime(zone).date
        // Where the clock jumps over the hour, it comes at the first moment after the jump.
        return (0..7).map { today.plus(it, DateTimeUnit.DAY) }.filter { it.dayOfWeek in reminder.days }.map { it.atTime(reminder.time).toInstant(zone) }.firstOrNull { it > now }
    }
    /** A phone that slept through the evening must not ask about it at night. */
    fun tooLate(planned: Instant, now: Instant): Boolean = now - planned > 3.hours
}

/** The phone's alarm for one moment, not exact to the second, so that no special permission is needed. */
interface Bell { fun ring(at: Instant); fun silence() }
/** The line that appears on the phone. It never says anything of what is written. */
interface Nudge { val allowed: Boolean; fun show(); fun hide() }
