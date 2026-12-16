package com.nmp90.mysimplediary.notes.api

import com.nmp90.mysimplediary.notes.api.domain.DayFact
import com.nmp90.mysimplediary.notes.api.domain.DayFacts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Counts what is in [notes]. */
public class FakeDayFacts(private val notes: FakeNotes) : DayFacts {
    override fun between(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, DayFact>> = notes.all.map { all ->
        all.filter { it.day in from..to && (it.text.isNotBlank() || it.track != null) }.groupBy { it.day }.mapValues { (_, l) -> DayFact(l.size, l.mapNotNull { it.track }.groupBy({ it.tracker }, { it.level }).mapValues { it.value.average() }) }
    }
}
