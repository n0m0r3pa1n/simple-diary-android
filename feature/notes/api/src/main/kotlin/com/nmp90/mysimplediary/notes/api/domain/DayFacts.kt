package com.nmp90.mysimplediary.notes.api.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** A day in numbers. [levels] holds the average of everything tracked that day; what was not tracked is not there, which is not the same as "okay". */
public data class DayFact(val notes: Int, val levels: Map<String, Double> = emptyMap())

/** The numbers behind the calendar and the insights. */
public interface DayFacts {
    /** Only days with entries. Both ends are included. */
    public fun between(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, DayFact>>
}
