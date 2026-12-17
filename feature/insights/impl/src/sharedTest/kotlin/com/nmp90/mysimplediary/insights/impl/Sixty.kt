package com.nmp90.mysimplediary.insights.impl

import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlin.time.Instant

val Monday = LocalDate(2026, 12, 14)

/** Two months of somebody who runs every third day, sleeps badly every fifth night and does not like Mondays. */
fun sixtyDays(): List<Note> { var id = 0L; return (1..60).flatMap { ago ->
    val day = Monday.minus(ago, DateTimeUnit.DAY); val run = ago % 3 == 0; val bad = ago % 5 == 0; val level = (4 + (if (run) 1 else 0) - (if (bad) 2 else 0) - (if (day.dayOfWeek == DayOfWeek.MONDAY) 2 else 0)).coerceIn(1, 5)
    fun note(text: String, track: Track?, vararg tags: String) = Note(++id, day, LocalTime(21, 10), text, tags.toList(), track, changed = Instant.fromEpochMilliseconds(0))
    listOfNotNull(note(if (run) "# Morning run\nCold hands, clear head." else "An ordinary day with a walk.", Track("feeling", level).takeIf { ago % 11 != 0 }, *(if (run) arrayOf("#sport") else if (ago % 2 == 0) arrayOf("#walk", "@Ana") else emptyArray())), note("", Track("sleep", if (bad) 2 else 4)))
} }
