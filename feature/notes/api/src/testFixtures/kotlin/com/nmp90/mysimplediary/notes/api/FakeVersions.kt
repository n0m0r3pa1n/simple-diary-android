package com.nmp90.mysimplediary.notes.api

import com.nmp90.mysimplediary.notes.api.domain.NoteVersion
import com.nmp90.mysimplediary.notes.api.domain.VersionsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** The same versions for every entry. Bringing one back changes the entry in [notes]. */
public class FakeVersions(private val notes: FakeNotes, versions: List<NoteVersion> = emptyList()) : VersionsRepository {
    public val all: MutableStateFlow<List<NoteVersion>> = MutableStateFlow(versions)
    override fun versions(note: Long): Flow<List<NoteVersion>> = all
    override suspend fun restore(note: Long, version: Long) { val v = all.value.first { it.id == version }; notes.all.update { l -> l.map { if (it.id == note) it.copy(text = v.text) else it } } }
}
