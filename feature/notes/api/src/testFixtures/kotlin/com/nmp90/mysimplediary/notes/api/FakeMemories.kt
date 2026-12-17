package com.nmp90.mysimplediary.notes.api

import com.nmp90.mysimplediary.notes.api.domain.Memories
import com.nmp90.mysimplediary.notes.api.domain.Note
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

public class FakeMemories(private val notes: FakeNotes) : Memories {
    override fun of(day: LocalDate): Flow<List<Note>> = notes.all.map { l -> l.filter { it.day.month == day.month && it.day.day == day.day && it.day.year < day.year }.sortedByDescending { it.day } }
    override val first: Flow<LocalDate?> = notes.all.map { l -> l.minOfOrNull { it.day } }
}
