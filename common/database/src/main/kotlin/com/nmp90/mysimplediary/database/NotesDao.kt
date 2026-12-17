package com.nmp90.mysimplediary.database

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

private const val NEWEST = "ORDER BY day DESC, date DESC, id DESC"

@Dao interface NotesDao {
    // ----- reading
    @Transaction @Query("SELECT * FROM notes WHERE id = :id") fun watch(id: Long): Flow<TaggedNote?>
    @Transaction @Query("SELECT * FROM notes WHERE id = :id") suspend fun get(id: Long): TaggedNote?
    @Transaction @Query("SELECT * FROM notes WHERE uuid = :uuid") suspend fun named(uuid: String): TaggedNote?
    @Transaction @Query("SELECT * FROM visible_notes WHERE day = :day $NEWEST") fun ofDay(day: String): Flow<List<TaggedNote>>
    @Transaction @Query("SELECT * FROM visible_notes WHERE day < :day $NEWEST") fun before(day: String): PagingSource<Int, TaggedNote>
    @Transaction @Query("SELECT * FROM visible_notes WHERE id IN (SELECT noteId FROM note_tags WHERE tag = :tag) $NEWEST") fun withTag(tag: String): PagingSource<Int, TaggedNote>
    @Query("SELECT COUNT(*) FROM visible_notes WHERE (:tag IS NULL OR id IN (SELECT noteId FROM note_tags WHERE tag = :tag)) AND day BETWEEN :from AND :to") fun count(tag: String?, from: String, to: String): Flow<Int>

    @Transaction @Query("SELECT * FROM visible_notes ORDER BY day, date, id") suspend fun everything(): List<TaggedNote>
    @Transaction @Query("SELECT * FROM visible_notes ORDER BY day, date, id") fun watchEverything(): Flow<List<TaggedNote>>

    @Transaction @Query("SELECT * FROM visible_notes WHERE substr(day, 6) IN (:dates) AND day < :before $NEWEST") fun onDates(dates: List<String>, before: String): Flow<List<TaggedNote>>
    @Query("SELECT MIN(day) FROM visible_notes") fun firstDay(): Flow<String?>

    // ----- pinned
    @Transaction @Query("SELECT * FROM visible_notes WHERE pinnedAt IS NOT NULL ORDER BY pinnedAt, id") fun pinned(): Flow<List<TaggedNote>>
    @Query("SELECT COUNT(*) FROM visible_notes WHERE pinnedAt IS NOT NULL AND id != :except") suspend fun pinnedBeside(except: Long): Int
    @Query("UPDATE notes SET pinnedAt = :at, updatedAt = :now WHERE id = :id") suspend fun pin(id: Long, at: Long?, now: Long)

    // ----- writing
    @Insert suspend fun add(note: NoteRow): Long
    @Update suspend fun change(note: NoteRow)
    @Query("UPDATE notes SET background = :background, updatedAt = :now WHERE id = :id") suspend fun background(id: Long, background: String?, now: Long)
    @Query("UPDATE notes SET font = :font, updatedAt = :now WHERE id = :id") suspend fun font(id: Long, font: String?, now: Long)

    // ----- tags
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addTags(tags: List<TagRow>)
    @Query("DELETE FROM note_tags WHERE noteId = :id") suspend fun clearTags(id: Long)
    @Query("SELECT t.tag AS tag, COUNT(*) AS count FROM note_tags t JOIN visible_notes n ON n.id = t.noteId GROUP BY t.tag ORDER BY count DESC, MAX(n.day) DESC, t.tag") fun tags(): Flow<List<TagCount>>
    @Query("SELECT DISTINCT tag FROM note_tags") suspend fun allTags(): List<String>

    // ----- versions
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun keep(version: VersionRow)
    @Query("SELECT * FROM note_versions WHERE noteId = :id ORDER BY savedAt DESC, id DESC") fun versions(id: Long): Flow<List<VersionRow>>
    @Query("SELECT * FROM note_versions WHERE id = :version") suspend fun version(version: Long): VersionRow?
    @Query("SELECT * FROM note_versions WHERE noteId = :id ORDER BY savedAt DESC, id DESC LIMIT 1") suspend fun lastVersion(id: Long): VersionRow?
    @Query("DELETE FROM note_versions WHERE noteId = :id AND id NOT IN (SELECT id FROM note_versions WHERE noteId = :id ORDER BY savedAt DESC, id DESC LIMIT :limit)") suspend fun trimVersions(id: Long, limit: Int)

    // ----- deleted
    @Query("UPDATE notes SET deletedAt = :at, pinnedAt = NULL, updatedAt = :now WHERE id = :id") suspend fun delete(id: Long, at: Long?, now: Long)
    @Transaction @Query("SELECT * FROM notes WHERE deletedAt > :after ORDER BY deletedAt DESC, id DESC") fun deleted(after: Long): Flow<List<TaggedNote>>
    @Query("DELETE FROM notes WHERE id = :id AND deletedAt IS NOT NULL") suspend fun erase(id: Long)
    @Query("DELETE FROM notes WHERE deletedAt <= :until") suspend fun eraseDeleted(until: Long): Int
    /** Entries emptied by the person, or begun with a background only, and left that way because the app was closed. Those of the old app have neither and are not touched. */
    @Query("SELECT id FROM notes WHERE deletedAt IS NULL AND trackerId IS NULL AND trim(text, char(32, 9, 10, 13, 160)) = '' AND updatedAt < :before AND (background IS NOT NULL OR font IS NOT NULL OR id IN (SELECT noteId FROM note_versions))") suspend fun leftEmpty(before: Long): List<Long>

    // ----- searching
    @Transaction @Query("""SELECT * FROM visible_notes AS n WHERE (:words IS NULL OR n.id IN (SELECT rowid FROM notes_fts WHERE notes_fts MATCH :words))
        AND (:tagCount = 0 OR (SELECT COUNT(*) FROM note_tags t WHERE t.noteId = n.id AND t.tag IN (:tags)) = :tagCount)
        AND (:tracker IS NULL OR n.trackerId = :tracker) AND (:anyLevel OR n.level IN (:levels)) AND (NOT :photos OR n.text LIKE '%](photo:%') AND n.day BETWEEN :from AND :to $NEWEST LIMIT :limit""")
    fun search(words: String?, tags: List<String>, tagCount: Int, tracker: String?, anyLevel: Boolean, levels: List<Int>, photos: Boolean, from: String, to: String, limit: Int): Flow<List<TaggedNote>>

    // ----- numbers
    @Query("SELECT day, COUNT(*) AS notes FROM visible_notes WHERE day BETWEEN :from AND :to GROUP BY day") fun counts(from: String, to: String): Flow<List<DayCount>>
    @Query("SELECT day, trackerId, AVG(level) AS average, COUNT(*) AS times FROM visible_notes WHERE trackerId IS NOT NULL AND level IS NOT NULL AND day BETWEEN :from AND :to GROUP BY day, trackerId") fun levels(from: String, to: String): Flow<List<DayLevel>>

    /** Every text that has a photo in it, whatever has become of the entry. */
    @Query("SELECT text FROM notes WHERE text LIKE '%](photo:%' UNION ALL SELECT text FROM note_versions WHERE text LIKE '%](photo:%'") suspend fun withPhotos(): List<String>
    @Query("SELECT DISTINCT background FROM notes WHERE background LIKE 'photo:%'") suspend fun photoBackgrounds(): List<String>
    @Transaction @Query("SELECT * FROM notes ORDER BY id") suspend fun allOfThem(): List<TaggedNote>
    @Query("SELECT * FROM note_versions ORDER BY savedAt, id") suspend fun allVersions(): List<VersionRow>
    @Query("UPDATE notes SET pinnedAt = NULL WHERE pinnedAt IS NOT NULL AND id NOT IN (SELECT id FROM visible_notes WHERE pinnedAt IS NOT NULL ORDER BY pinnedAt DESC, id DESC LIMIT :limit)") suspend fun unpinBeyond(limit: Int)
    @Query("SELECT COUNT(*) FROM notes") suspend fun rows(): Int
}
