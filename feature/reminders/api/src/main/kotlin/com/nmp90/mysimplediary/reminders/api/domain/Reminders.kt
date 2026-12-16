package com.nmp90.mysimplediary.reminders.api.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalTime

public data class Reminder(val on: Boolean = false, val time: LocalTime = LocalTime(21, 30))

public interface Reminders {
    public val daily: Flow<Reminder>
    public suspend fun set(reminder: Reminder)
}
