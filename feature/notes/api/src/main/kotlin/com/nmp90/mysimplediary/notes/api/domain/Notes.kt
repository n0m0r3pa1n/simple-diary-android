package com.nmp90.mysimplediary.notes.api.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Reading and writing entries. Nothing here ever returns a deleted entry or one with nothing in it. */
public interface NotesRepository {
    /** Also an entry that is empty at the moment, because the person may be writing it. Null once it is gone. */
    public fun note(id: Long): Flow<Note?>
    /** Newest first. */
    public fun ofDay(day: LocalDate): Flow<List<Note>>
    public fun before(day: LocalDate): Flow<PagingData<Note>>

    public fun tags(): Flow<List<TagUse>>
    public fun withTag(tag: String): Flow<PagingData<Note>>
    public fun sizeOf(tag: String): Flow<TagSize>

    /**
     * Writes what the editor has, as often as it likes. Returns the id, or null while a new entry has nothing in it yet.
     * Tags written in the text count too. What the entry said before this sitting is kept as a version.
     */
    public suspend fun save(draft: NoteDraft): Long?
    /** Makes room for an entry that has nothing in it yet, because the person begins with its background. If nothing follows, [leave] takes it away. */
    public suspend fun begin(draft: NoteDraft): Long
    /** The entry that was made with this [NoteDraft.uuid]. */
    public suspend fun find(uuid: String): Long?

    /** The person left the editor. An entry without a word goes: to the deleted ones if it ever said something, or away for good. */
    public suspend fun leave(id: Long)

    public suspend fun setBackground(id: Long, background: String?)
    public suspend fun setFont(id: Long, font: String?)

    public val pinned: Flow<List<PinnedNote>>
    /** False when [MAX_PINNED] others are in sight already. */
    public suspend fun pin(id: Long): Boolean
    public suspend fun unpin(id: Long)

    public companion object { public const val MAX_PINNED: Int = 3 }
}

/** Deleted entries wait [DAYS] days. */
public interface TrashRepository {
    public val deleted: Flow<List<DeletedNote>>
    public suspend fun delete(id: Long)
    public suspend fun restore(id: Long)
    public suspend fun erase(id: Long)

    public companion object { public const val DAYS: Int = 30 }
}

/** The whole diary at once, the oldest first, for taking it out. Nothing deleted and nothing empty. */
public interface WholeDiary {
    public suspend fun entries(): List<Note>
    public val size: Flow<Int>
    /** The same, again after every change, for what is counted from everything. */
    public val all: Flow<List<Note>>
}

/** The same day in the years before. */
public interface Memories {
    /** The newest first. The 29th of February is remembered on the 28th in the years that do not have it. */
    public fun of(day: LocalDate): Flow<List<Note>>
    /** The day of the very first entry. */
    public val first: Flow<LocalDate?>
}

/** The photos that some entry still shows: one that is there, one that waits among the deleted, or an older version of either. */
public interface PhotosInUse { public suspend fun ids(): Set<String> }

public interface VersionsRepository {
    /** Newest first, at most [LIMIT]. */
    public fun versions(note: Long): Flow<List<NoteVersion>>
    /** Brings a version back. What the entry says now becomes a version, so this can be undone as well. */
    public suspend fun restore(note: Long, version: Long)

    public companion object { public const val LIMIT: Int = 20 }
}
