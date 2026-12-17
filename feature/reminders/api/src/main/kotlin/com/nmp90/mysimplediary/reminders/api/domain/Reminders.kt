package com.nmp90.mysimplediary.reminders.api.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** Comes once a day, on the chosen [days]. With [skipWritten] it does not come on a day that already has an entry. The first one has the id [FIRST] and is always there. */
public data class Reminder(val on: Boolean = false, val time: LocalTime = LocalTime(21, 30), val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(), val skipWritten: Boolean = true, val id: Int = FIRST) { public companion object { public const val FIRST: Int = 1; public const val MOST: Int = 5 } }

public interface Reminders {
    /** The first one, which everybody has. */
    public val daily: Flow<Reminder>
    /** All of them, the first one first. More than one come with Plus, and stay when it ends. */
    public val all: Flow<List<Reminder>>
    /** Changes the one with the same id, or adds it. */
    public suspend fun set(reminder: Reminder)
    public suspend fun remove(id: Int)
}
