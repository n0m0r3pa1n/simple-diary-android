package com.nmp90.mysimplediary.notes.impl.data

import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.database.NoteRow
import com.nmp90.mysimplediary.database.TagRow
import com.nmp90.mysimplediary.database.VersionRow
import com.nmp90.mysimplediary.notes.api.domain.ArchivedNote
import com.nmp90.mysimplediary.notes.api.domain.ArchivedVersion
import com.nmp90.mysimplediary.notes.api.domain.NotesArchive
import com.nmp90.mysimplediary.notes.api.domain.TrashRepository
import com.nmp90.mysimplediary.notes.api.domain.VersionsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.days

@Inject @ContributesBinding(AppScope::class)
class StoredArchive(private val db: DiaryDatabase, private val clock: DiaryClock) : NotesArchive {
    private val notes = db.notes()

    override suspend fun read(): List<ArchivedNote> = db.together {
        val versions = notes.allVersions().groupBy { it.noteId }
        // The old app left an empty entry for each day it was opened. They are nobody's words.
        notes.allOfThem().filter { it.note.run { text.isNotBlank() || trackerId != null || background != null || font != null || id in versions } }.map { (n, tags) ->
            ArchivedNote(n.uuid, n.text, n.date, n.day, n.minute, n.writtenAt, n.updatedAt, n.deletedAt, n.pinnedAt, n.background, n.font, n.trackerId, n.level, tags.sorted(), versions[n.id].orEmpty().map { ArchivedVersion(it.text, it.savedAt) })
        }
    }

    override suspend fun merge(notes: List<ArchivedNote>): Int = withContext(NonCancellable) { db.together { val long = (clock.now() - TrashRepository.DAYS.days).toEpochMilliseconds(); notes.count { bring(it, long) }.also { this@StoredArchive.notes.unpinBeyond(PINNED) } } }

    private suspend fun bring(n: ArchivedNote, long: Long): Boolean {
        if (n.uuid.isBlank() || runCatching { LocalDate.parse(n.day) }.isFailure || n.deletedAt.let { it != null && it <= long }) return false
        val mine = notes.named(n.uuid)?.note; val newer = mine == null || n.updatedAt > mine.updatedAt
        fun row(id: Long?) = NoteRow(id, n.text, n.date, n.uuid, n.day, n.minute?.coerceIn(0, 24 * 60 - 1), n.writtenAt, n.updatedAt, n.deletedAt, n.pinnedAt, n.background, n.font, n.tracker, n.level)
        val id = if (mine == null) notes.add(row(null)) else mine.id!!.also { if (newer) notes.change(row(it)) }
        if (newer) { notes.clearTags(id); notes.addTags(n.tags.map { TagRow(id, it) }) }
        // Two phones, two texts: the one that stays behind can still be read among the previous versions.
        val lost = if (mine == null || mine.text == n.text) null else if (newer) ArchivedVersion(mine.text, mine.writtenAt) else ArchivedVersion(n.text, n.writtenAt)
        for (v in n.versions + listOfNotNull(lost)) if (v.text.isNotBlank()) notes.keep(VersionRow(noteId = id, text = v.text, savedAt = v.savedAt)); notes.trimVersions(id, VersionsRepository.LIMIT)
        return newer
    }
    private companion object { const val PINNED = 3 }
}
