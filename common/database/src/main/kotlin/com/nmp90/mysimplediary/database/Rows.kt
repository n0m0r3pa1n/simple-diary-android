package com.nmp90.mysimplediary.database

import androidx.room.ColumnInfo
import androidx.room.DatabaseView
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * One entry. The first three columns are the whole table of the old app.
 *
 * [day] and [minute] are what the clock on the wall said, so a journey to another time zone never moves an entry to another day.
 * [minute] is empty when the old app did not know the hour. [date] only keeps the order within a day.
 */
@Entity(tableName = "notes", indices = [Index("uuid", unique = true), Index("day")])
data class NoteRow(
    @PrimaryKey(autoGenerate = true) val id: Long? = null,
    val text: String,
    val date: Long,
    @ColumnInfo(defaultValue = "") val uuid: String,
    @ColumnInfo(defaultValue = "") val day: String,
    val minute: Int? = null,
    /** When the text last changed. Apart from [updatedAt], so that a new background does not look like new words. */
    @ColumnInfo(defaultValue = "0") val writtenAt: Long,
    /** When anything at all changed, for the backup. */
    @ColumnInfo(defaultValue = "0") val updatedAt: Long,
    val deletedAt: Long? = null,
    val pinnedAt: Long? = null,
    val background: String? = null,
    val font: String? = null,
    val trackerId: String? = null,
    val level: Int? = null,
)

/** Every entry that has something in it and is not deleted. The old app made an empty one each day; those stay in the table and are never shown. */
@DatabaseView(VISIBLE, viewName = "visible_notes")
data class VisibleNote(@Embedded val note: NoteRow)

internal const val VISIBLE = "SELECT * FROM notes WHERE deletedAt IS NULL AND ((trackerId IS NOT NULL AND level IS NOT NULL) OR trim(text, char(32, 9, 10, 13, 160)) != '')"

/** A tag with its "#" or a person with the "@". */
@Entity(tableName = "note_tags", primaryKeys = ["noteId", "tag"], indices = [Index("tag")], foreignKeys = [ForeignKey(NoteRow::class, ["id"], ["noteId"], onDelete = ForeignKey.CASCADE)])
data class TagRow(val noteId: Long, val tag: String)

@Entity(tableName = "trackers")
data class TrackerRow(@PrimaryKey val id: String, val name: String, val question: String, val character: String, val tint: Int, val position: Int, val active: Boolean, val updatedAt: Long)

/** What an entry said before it was changed. The pair of columns is unique, so that restoring a backup twice adds nothing. */
@Entity(tableName = "note_versions", indices = [Index("noteId", "savedAt", unique = true)], foreignKeys = [ForeignKey(NoteRow::class, ["id"], ["noteId"], onDelete = ForeignKey.CASCADE)])
data class VersionRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val noteId: Long, val text: String, val savedAt: Long)

@Fts4(contentEntity = NoteRow::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "notes_fts")
data class NoteWords(val text: String)

data class TaggedNote(@Embedded val note: NoteRow, @Relation(parentColumn = "id", entityColumn = "noteId", entity = TagRow::class, projection = ["tag"]) val tags: List<String>)
data class TagCount(val tag: String, val count: Int)
data class DayCount(val day: String, val notes: Int)
data class DayLevel(val day: String, val trackerId: String, val average: Double, val times: Int)
