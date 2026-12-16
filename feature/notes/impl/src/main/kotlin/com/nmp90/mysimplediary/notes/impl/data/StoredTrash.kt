package com.nmp90.mysimplediary.notes.impl.data

import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.notes.api.domain.DeletedNote
import com.nmp90.mysimplediary.notes.api.domain.NoteVersion
import com.nmp90.mysimplediary.notes.api.domain.TrashRepository
import com.nmp90.mysimplediary.notes.api.domain.VersionsRepository
import com.nmp90.mysimplediary.database.VersionRow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

@Inject @ContributesBinding(AppScope::class)
class StoredTrash(private val db: DiaryDatabase, private val clock: DiaryClock) : TrashRepository {
    private val notes = db.notes()
    private val now get() = clock.now().toEpochMilliseconds()
    private val limit get() = (clock.now() - TrashRepository.DAYS.days).toEpochMilliseconds()

    @OptIn(ExperimentalCoroutinesApi::class)
    override val deleted: Flow<List<DeletedNote>> = clock.days().flatMapLatest { today ->
        notes.deleted(limit).map { all -> all.map { n ->
            val on = Instant.fromEpochMilliseconds(n.note.deletedAt!!).toLocalDateTime(clock.zone()).date
            DeletedNote(n.toNote(), (TrashRepository.DAYS - on.daysUntil(today)).coerceIn(1, TrashRepository.DAYS))
        } }
    }.distinctUntilChanged()

    private suspend fun surely(work: suspend () -> Unit) = withContext(NonCancellable) { db.together(work) }
    override suspend fun delete(id: Long) = surely { notes.delete(id, now, now) }
    override suspend fun restore(id: Long) = surely { notes.delete(id, null, now) }
    override suspend fun erase(id: Long) = surely { notes.erase(id) }
    internal suspend fun eraseOld() = surely { notes.eraseDeleted(limit) }
}

/** Tidies up when the diary opens and again each new day while it stays open. */
@Inject @ContributesIntoSet(AppScope::class)
class Tidying(private val notes: StoredNotes, private val trash: StoredTrash, private val clock: DiaryClock) : StartTask {
    override suspend fun run() { notes.closeLeftEmpty(); clock.days().collect { trash.eraseOld() } }
}

@Inject @ContributesBinding(AppScope::class)
class StoredVersions(private val db: DiaryDatabase, private val clock: DiaryClock) : VersionsRepository {
    private val notes = db.notes()
    override fun versions(note: Long): Flow<List<NoteVersion>> = notes.versions(note).map { all -> all.map { NoteVersion(it.id, it.text, Instant.fromEpochMilliseconds(it.savedAt)) } }.distinctUntilChanged()

    override suspend fun restore(note: Long, version: Long) = withContext(NonCancellable) { db.together {
        val now = notes.get(note)?.note; val back = notes.version(version)
        if (now != null && back != null && back.noteId == note && back.text != now.text) {
            if (now.text.isNotBlank()) notes.keep(VersionRow(noteId = note, text = now.text, savedAt = now.writtenAt))
            clock.now().toEpochMilliseconds().let { notes.change(now.copy(text = back.text, writtenAt = it, updatedAt = it)) }; notes.trimVersions(note, VersionsRepository.LIMIT)
        }
    } }
}
