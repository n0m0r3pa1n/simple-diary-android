package com.nmp90.mysimplediary.notes.impl.data

import com.nmp90.mysimplediary.database.NoteRow
import com.nmp90.mysimplediary.database.TaggedNote
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Instant

internal const val FIRST_DAY = "0000-00-00"
internal const val LAST_DAY = "9999-99-99"

internal fun TaggedNote.toNote(): Note = note.run {
    Note(id!!, LocalDate.parse(day), minute?.let { LocalTime(it / 60, it % 60) }, text, tags.sortedWith(compareBy({ it.startsWith("@") }, { it.lowercase() })), track(), background, font, pinnedAt != null, Instant.fromEpochMilliseconds(updatedAt), uuid)
}

internal fun NoteRow.track(): Track? { val t = trackerId; val l = level; return if (t != null && l != null && l in Track.LEVELS) Track(t, l) else null }
