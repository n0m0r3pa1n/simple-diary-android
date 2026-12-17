package com.nmp90.mysimplediary.notes.api.domain

import kotlinx.serialization.Serializable

/** One entry with everything the diary knows about it, deleted ones too. Moments are in milliseconds; [day] and [minute] are by the clock on the wall. The names of the fields are in people's backups and never change. */
@Serializable public data class ArchivedNote(
    val uuid: String, val text: String, val date: Long, val day: String, val minute: Int? = null, val writtenAt: Long, val updatedAt: Long, val deletedAt: Long? = null, val pinnedAt: Long? = null,
    val background: String? = null, val font: String? = null, val tracker: String? = null, val level: Int? = null, val tags: List<String> = emptyList(), val versions: List<ArchivedVersion> = emptyList(),
)
@Serializable public data class ArchivedVersion(val text: String, val savedAt: Long)

/** All entries at once, for a backup and for bringing one back. */
public interface NotesArchive {
    public suspend fun read(): List<ArchivedNote>
    /** Adds those that are not here. Of two that are the same entry the newer stays, and the words of the other become a previous version. All of it happens, or nothing. Returns how many were added or made newer. */
    public suspend fun merge(notes: List<ArchivedNote>): Int
}
