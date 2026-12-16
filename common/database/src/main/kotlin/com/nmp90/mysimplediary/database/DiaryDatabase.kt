package com.nmp90.mysimplediary.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.immediateTransaction
import androidx.room.migration.Migration
import androidx.room.useWriterConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Database(entities = [NoteRow::class, TagRow::class, TrackerRow::class, VersionRow::class, NoteWords::class], views = [VisibleNote::class], version = 2)
abstract class DiaryDatabase : RoomDatabase() {
    abstract fun notes(): NotesDao
    abstract fun trackers(): TrackersDao

    /** Everything in [work] happens, or none of it. */
    suspend fun <T> together(work: suspend () -> T): T = useWriterConnection { c -> c.immediateTransaction { work() } }
}

/** From the old app. It runs inside one transaction: if anything goes wrong, the old tables are as they were. */
internal class FromTheOldApp(private val zone: () -> TimeZone) : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        for (column in listOf("uuid TEXT NOT NULL DEFAULT ''", "day TEXT NOT NULL DEFAULT ''", "minute INTEGER", "writtenAt INTEGER NOT NULL DEFAULT 0", "updatedAt INTEGER NOT NULL DEFAULT 0", "deletedAt INTEGER", "pinnedAt INTEGER", "background TEXT", "font TEXT", "trackerId TEXT", "level INTEGER")) connection.execSQL("ALTER TABLE notes ADD COLUMN $column")
        fillIn(connection)
        for (sql in NEW_TABLES) connection.execSQL(sql)
    }

    /** The old app wrote only a moment. The day and the hour are read from it once, in the zone the person is in now. */
    private fun fillIn(c: SQLiteConnection) {
        val here = zone(); val notes = ArrayList<Pair<Long, Long>>()
        c.prepare("SELECT id, date FROM notes").use { while (it.step()) notes += it.getLong(0) to it.getLong(1) }
        c.prepare("UPDATE notes SET uuid = lower(hex(randomblob(16))), writtenAt = date, updatedAt = date, day = ?, minute = ? WHERE id = ?").use { s ->
            for ((id, date) in notes) {
                val at = Instant.fromEpochMilliseconds(date).toLocalDateTime(here)
                // A day picked from the old calendar was written as midnight sharp. Nobody wrote then; the hour is simply unknown.
                val unknown = at.hour == 0 && at.minute == 0 && at.second == 0 && at.nanosecond == 0
                s.bindText(1, at.date.toString()); if (unknown) s.bindNull(2) else s.bindLong(2, at.hour * 60L + at.minute); s.bindLong(3, id); s.step(); s.reset()
            }
        }
    }

    // Word for word what Room makes for a new database; Room compares the two when it opens.
    private companion object {
        val NEW_TABLES = listOf(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_notes_uuid` ON `notes` (`uuid`)",
            "CREATE INDEX IF NOT EXISTS `index_notes_day` ON `notes` (`day`)",
            "CREATE TABLE IF NOT EXISTS `note_tags` (`noteId` INTEGER NOT NULL, `tag` TEXT NOT NULL, PRIMARY KEY(`noteId`, `tag`), FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_note_tags_tag` ON `note_tags` (`tag`)",
            "CREATE TABLE IF NOT EXISTS `trackers` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `question` TEXT NOT NULL, `character` TEXT NOT NULL, `tint` INTEGER NOT NULL, `position` INTEGER NOT NULL, `active` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `note_versions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `noteId` INTEGER NOT NULL, `text` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_note_versions_noteId_savedAt` ON `note_versions` (`noteId`, `savedAt`)",
            "CREATE VIRTUAL TABLE IF NOT EXISTS `notes_fts` USING FTS4(`text` TEXT NOT NULL, tokenize=unicode61, content=`notes`)",
            "CREATE VIEW `visible_notes` AS $VISIBLE",
            "INSERT INTO notes_fts(notes_fts) VALUES('rebuild')",
        )
    }
}
