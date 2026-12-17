package com.nmp90.mysimplediary.reminders.api.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** One reminder a day, on the chosen [days]. With [skipWritten] it does not come on a day that already has an entry. */
public data class Reminder(val on: Boolean = false, val time: LocalTime = LocalTime(21, 30), val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(), val skipWritten: Boolean = true)

public interface Reminders {
    public val daily: Flow<Reminder>
    public suspend fun set(reminder: Reminder)
}
