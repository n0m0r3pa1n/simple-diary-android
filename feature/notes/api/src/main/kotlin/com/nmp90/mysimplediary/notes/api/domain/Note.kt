package com.nmp90.mysimplediary.notes.api.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Instant

/** One entry of the diary. [text] is Markdown and is the whole truth; everything else is around it. */
public data class Note(
    val id: Long,
    val day: LocalDate,
    /** What the clock on the wall said. Null when nobody knows: old notes with a picked date and entries written later for a past day. */
    val time: LocalTime?,
    val text: String,
    /** Tags with "#" and people with "@". */
    val tags: List<String> = emptyList(),
    val track: Track? = null,
    val background: String? = null,
    val font: String? = null,
    val pinned: Boolean = false,
    val changed: Instant,
    /** The same on every phone and in every copy. */
    val uuid: String = "",
)

/** How something the person keeps track of was: 1 is awful, 5 is great. */
public data class Track(val tracker: String, val level: Int) { init { require(level in LEVELS) { "level $level" } } public companion object { public val LEVELS: IntRange = 1..5 } }

/**
 * What the editor hands over. Without an [id] it is new, and without a [day] it is for now, or for the day it already has.
 * [uuid] is a name the editor gives a new entry before its first word, so that the entry is found again even when the app was closed in between.
 * [font] is only for a new one; later it changes with [NotesRepository.setFont].
 */
public data class NoteDraft(val id: Long? = null, val day: LocalDate? = null, val text: String = "", val tags: List<String> = emptyList(), val track: Track? = null, val uuid: String? = null, val font: String? = null)

/** An entry kept in sight, with how far its boxes have come, when it has any. */
public data class PinnedNote(val note: Note, val title: String, val done: Int, val total: Int, val next: String?)
public data class DeletedNote(val note: Note, val daysLeft: Int)
public data class NoteVersion(val id: Long, val text: String, val written: Instant)
public data class TagUse(val tag: String, val notes: Int)
/** How many entries a tag has, and how many of them are from this month. */
public data class TagSize(val all: Int, val thisMonth: Int)

/** The photo under an entry whose [background] is a photo of the person, or null. */
public fun photoOfBackground(background: String?): String? = background?.takeIf { it.startsWith("photo:") }?.split(':')?.getOrNull(1)
