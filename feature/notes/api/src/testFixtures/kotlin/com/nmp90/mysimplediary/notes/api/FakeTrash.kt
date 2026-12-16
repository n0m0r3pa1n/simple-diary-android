package com.nmp90.mysimplediary.notes.api

import com.nmp90.mysimplediary.notes.api.domain.DeletedNote
import com.nmp90.mysimplediary.notes.api.domain.TrashRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Takes entries out of [notes] and puts them back. */
public class FakeTrash(private val notes: FakeNotes) : TrashRepository {
    override val deleted: MutableStateFlow<List<DeletedNote>> = MutableStateFlow(emptyList())
    override suspend fun delete(id: Long) { val n = notes.all.value.firstOrNull { it.id == id } ?: return; notes.all.update { it - n }; deleted.update { it + DeletedNote(n, TrashRepository.DAYS) } }
    override suspend fun restore(id: Long) { val n = deleted.value.firstOrNull { it.note.id == id } ?: return; deleted.update { it - n }; notes.all.update { it + n.note } }
    override suspend fun erase(id: Long): Unit = deleted.update { l -> l.filterNot { it.note.id == id } }
}
