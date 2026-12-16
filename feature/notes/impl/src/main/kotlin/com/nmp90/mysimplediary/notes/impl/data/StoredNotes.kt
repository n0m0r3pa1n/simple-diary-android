package com.nmp90.mysimplediary.notes.impl.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.map
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.database.NoteRow
import com.nmp90.mysimplediary.database.TagRow
import com.nmp90.mysimplediary.database.TaggedNote
import com.nmp90.mysimplediary.database.VersionRow
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.markdown.Tags
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository.Companion.MAX_PINNED
import com.nmp90.mysimplediary.notes.api.domain.PinnedNote
import com.nmp90.mysimplediary.notes.api.domain.TagSize
import com.nmp90.mysimplediary.notes.api.domain.TagUse
import com.nmp90.mysimplediary.notes.api.domain.VersionsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Inject @ContributesBinding(AppScope::class)
class StoredNotes(private val db: DiaryDatabase, private val clock: DiaryClock) : NotesRepository {
    private val notes = db.notes()
    private val now get() = clock.now().toEpochMilliseconds()

    override fun note(id: Long): Flow<Note?> = notes.watch(id).map { it?.takeIf { n -> n.note.deletedAt == null }?.toNote() }.distinctUntilChanged()
    override fun ofDay(day: LocalDate): Flow<List<Note>> = notes.ofDay(day.toString()).map { all -> all.map(TaggedNote::toNote) }.distinctUntilChanged()
    override fun before(day: LocalDate): Flow<PagingData<Note>> = pages { notes.before(day.toString()) }
    override fun tags(): Flow<List<TagUse>> = notes.tags().map { all -> all.map { TagUse(it.tag, it.count) } }.distinctUntilChanged()
    override fun withTag(tag: String): Flow<PagingData<Note>> = pages { notes.withTag(tag) }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun sizeOf(tag: String): Flow<TagSize> = clock.days().map { LocalDate(it.year, it.month, 1) }.distinctUntilChanged().flatMapLatest { month ->
        combine(notes.count(tag, FIRST_DAY, LAST_DAY), notes.count(tag, month.toString(), "${month.toString().take(7)}-99"), ::TagSize)
    }.distinctUntilChanged()

    private fun pages(source: () -> PagingSource<Int, TaggedNote>): Flow<PagingData<Note>> = Pager(PagingConfig(pageSize = 30, enablePlaceholders = false), pagingSourceFactory = source).flow.map { page -> page.map(TaggedNote::toNote) }

    // Everything below is finished even when the person leaves the screen at that very moment.
    private suspend fun <T> surely(work: suspend () -> T): T = withContext(NonCancellable) { db.together(work) }

    override suspend fun save(draft: NoteDraft): Long? = surely {
        val blank = draft.text.isBlank() && draft.track == null; val old = old(draft)
        if (old != null) { change(old, draft, blank); old.note.id } else if (blank || draft.id != null && draft.uuid == null) null else add(draft)
    }
    override suspend fun begin(draft: NoteDraft): Long = surely { old(draft)?.note?.id ?: add(draft) }
    override suspend fun find(uuid: String): Long? = notes.named(uuid)?.takeIf { it.note.deletedAt == null }?.note?.id
    private suspend fun old(draft: NoteDraft) = draft.id?.let { notes.get(it) } ?: draft.uuid?.let { notes.named(it) }

    @OptIn(ExperimentalUuidApi::class)
    private suspend fun add(draft: NoteDraft): Long {
        val moment = clock.now().toLocalDateTime(clock.zone()); val day = checked(draft.day ?: moment.date)
        // Written today, it has an hour. Written for another day, only the person knows when it was.
        val time = moment.time.takeIf { day == moment.date }
        val id = notes.add(NoteRow(text = draft.text, date = if (time == null) startOf(day) else now, uuid = draft.uuid ?: Uuid.random().toHexString(), day = day.toString(), minute = time?.let { it.hour * 60 + it.minute }, writtenAt = now, updatedAt = now, trackerId = draft.track?.tracker, level = draft.track?.level, font = draft.font))
        tag(id, draft)
        return id
    }

    private suspend fun change(old: TaggedNote, draft: NoteDraft, blank: Boolean) {
        val was = old.note; val id = was.id!!; val day = checked(draft.day ?: LocalDate.parse(was.day)); val moved = day.toString() != was.day
        val next = was.copy(text = draft.text, day = day.toString(), date = if (moved) startOf(day, was.minute) else was.date, trackerId = draft.track?.tracker, level = draft.track?.level)
        val tags = Tags.together(draft.tags, draft.text, notes.allTags())
        if (next == was && tags.toSet() == old.tags.toSet()) return
        if (next.text != was.text && was.text.isNotBlank() && (blank || now - was.writtenAt >= SITTING.inWholeMilliseconds)) keep(was)
        notes.change(next.copy(writtenAt = if (next.text == was.text) was.writtenAt else now, updatedAt = now)); tag(id, draft)
    }

    private suspend fun keep(was: NoteRow) { notes.keep(VersionRow(noteId = was.id!!, text = was.text, savedAt = was.writtenAt)); notes.trimVersions(was.id!!, VersionsRepository.LIMIT) }
    private suspend fun tag(id: Long, draft: NoteDraft) { val tags = Tags.together(draft.tags, draft.text, notes.allTags()); notes.clearTags(id); notes.addTags(tags.map { TagRow(id, it) }) }
    private fun checked(day: LocalDate) = day.also { require(it <= clock.today()) { "an entry for $it, which has not come yet" } }
    private fun startOf(day: LocalDate, minute: Int? = null) = day.atTime(LocalTime((minute ?: 0) / 60, (minute ?: 0) % 60)).toInstant(clock.zone()).toEpochMilliseconds()

    override suspend fun leave(id: Long) = surely { close(id) }
    private suspend fun close(id: Long) {
        val note = notes.get(id)?.note ?: return
        if (note.deletedAt != null || note.text.isNotBlank() || note.track() != null) return
        val last = notes.lastVersion(id)
        if (last != null) notes.change(note.copy(text = last.text)) // it waits among the deleted with its last words
        notes.delete(id, now, now); if (last == null) notes.erase(id)
    }
    /** For entries emptied just before the app was closed, when nobody could say "leave". Not those of the last day: the editor may come back to them. */
    internal suspend fun closeLeftEmpty() = surely { notes.leftEmpty((clock.now() - 1.days).toEpochMilliseconds()).forEach { close(it) } }

    override suspend fun setBackground(id: Long, background: String?) = surely { notes.background(id, background, now) }
    override suspend fun setFont(id: Long, font: String?) = surely { notes.font(id, font, now) }

    override val pinned: Flow<List<PinnedNote>> = notes.pinned().map { all -> all.map { n -> n.toNote().let { note ->
        val list = Markdown.checklist(note.text); PinnedNote(note, Markdown.title(note.text) ?: Markdown.plain(note.text).lineSequence().first(), list?.done ?: 0, list?.total ?: 0, list?.next)
    } } }.distinctUntilChanged()
    override suspend fun pin(id: Long): Boolean = surely { if (notes.pinnedBeside(id) >= MAX_PINNED) false else { notes.pin(id, now, now); true } }
    override suspend fun unpin(id: Long) = surely { notes.pin(id, null, now) }

    private companion object { /** Changes this close to each other are one sitting and make one version. */ val SITTING = 5.minutes }
}
