package com.nmp90.mysimplediary.notes.api

import androidx.paging.PagingData
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.PinnedNote
import com.nmp90.mysimplediary.notes.api.domain.TagSize
import com.nmp90.mysimplediary.notes.api.domain.TagUse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** A diary in memory for tests of screens. It keeps what it is told and has none of the finer rules, which are tested on the real one. */
public class FakeNotes(notes: List<Note> = emptyList(), private val clock: DiaryClock = FakeClock()) : NotesRepository {
    public val all: MutableStateFlow<List<Note>> = MutableStateFlow(notes)
    private fun change(id: Long, change: (Note) -> Note) = all.update { l -> l.map { if (it.id == id) change(it) else it } }
    private fun newest(keep: (Note) -> Boolean) = all.map { l -> l.filter { keep(it) && (it.text.isNotBlank() || it.track != null) }.sortedWith(compareByDescending<Note> { it.day }.thenByDescending { it.time }.thenByDescending { it.id }) }

    override fun note(id: Long): Flow<Note?> = all.map { l -> l.firstOrNull { it.id == id } }
    override fun ofDay(day: LocalDate): Flow<List<Note>> = newest { it.day == day }
    override fun before(day: LocalDate): Flow<PagingData<Note>> = newest { it.day < day }.map { PagingData.from(it) }
    override fun tags(): Flow<List<TagUse>> = all.map { l -> l.flatMap { it.tags }.groupingBy { it }.eachCount().map { TagUse(it.key, it.value) }.sortedByDescending { it.notes } }
    override fun withTag(tag: String): Flow<PagingData<Note>> = newest { tag in it.tags }.map { PagingData.from(it) }
    override fun sizeOf(tag: String): Flow<TagSize> = newest { tag in it.tags }.map { l -> TagSize(l.size, l.count { it.day.year == clock.today().year && it.day.month == clock.today().month }) }

    private var last = 0L
    private val names = HashMap<String, Long>()
    /** The next saves fail, as on a full phone. */
    public var full: Boolean = false
    override suspend fun find(uuid: String): Long? = names[uuid]?.takeIf { id -> all.value.any { it.id == id } }
    override suspend fun begin(draft: NoteDraft): Long = draft.id ?: draft.uuid?.let { find(it) } ?: add(draft)
    override suspend fun save(draft: NoteDraft): Long? {
        check(!full) { "no space" }
        val id = draft.id ?: draft.uuid?.let { find(it) }; if (id != null) { change(id) { it.copy(day = draft.day ?: it.day, text = draft.text, tags = draft.tags, track = draft.track) }; return id }
        return if (draft.text.isBlank() && draft.track == null) null else add(draft)
    }
    private fun add(draft: NoteDraft): Long {
        val new = maxOf(last, all.value.maxOfOrNull { it.id } ?: 0) + 1; last = new; val day = draft.day ?: clock.today()
        all.update { it + Note(new, day, LocalTime(18, 45).takeIf { day == clock.today() }, draft.text, draft.tags, draft.track, font = draft.font, changed = clock.now()) }; draft.uuid?.let { names[it] = new }; return new
    }
    override suspend fun leave(id: Long): Unit = all.update { l -> l.filterNot { it.id == id && it.text.isBlank() && it.track == null } }
    override suspend fun setBackground(id: Long, background: String?): Unit = change(id) { it.copy(background = background) }
    override suspend fun setFont(id: Long, font: String?): Unit = change(id) { it.copy(font = font) }
    override val pinned: Flow<List<PinnedNote>> = all.map { l -> l.filter { it.pinned }.map { PinnedNote(it, it.text.lineSequence().first().removePrefix("# "), 0, 0, null) } }
    override suspend fun pin(id: Long): Boolean = if (all.value.count { it.pinned && it.id != id } >= NotesRepository.MAX_PINNED) false else { change(id) { it.copy(pinned = true) }; true }
    override suspend fun unpin(id: Long): Unit = change(id) { it.copy(pinned = false) }
}
