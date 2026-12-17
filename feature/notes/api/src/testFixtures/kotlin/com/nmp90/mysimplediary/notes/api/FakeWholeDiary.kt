package com.nmp90.mysimplediary.notes.api

import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.WholeDiary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

public class FakeWholeDiary(private val notes: FakeNotes) : WholeDiary { override suspend fun entries(): List<Note> = notes.all.value.sortedWith(compareBy({ it.day }, { it.id })); override val size: Flow<Int> = notes.all.map { it.size }; override val all: Flow<List<Note>> = notes.all.map { entries() } }
