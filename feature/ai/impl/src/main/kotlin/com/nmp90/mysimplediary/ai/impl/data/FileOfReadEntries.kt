package com.nmp90.mysimplediary.ai.impl.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.nmp90.mysimplediary.ai.impl.domain.Read
import com.nmp90.mysimplediary.ai.impl.domain.ReadEntries
import com.nmp90.mysimplediary.base.DiaryDispatchers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.withContext
import java.io.File

/** A file of its own, beside the models, where no backup looks. Nothing in it is words. When it is damaged Android begins a new one, and the diary is read again. */
@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class)
class FileOfReadEntries(context: Context, private val on: DiaryDispatchers) : ReadEntries {
    private val file = object : SQLiteOpenHelper(context, File(context.noBackupFilesDir, "meaning.db").path, null, VERSION) {
        override fun onCreate(db: SQLiteDatabase) { db.execSQL("CREATE TABLE read (note INTEGER PRIMARY KEY, stamp INTEGER NOT NULL, vectors BLOB NOT NULL, each INTEGER NOT NULL)") }
        /** Another way of reading makes the old numbers useless. */
        override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) { db.execSQL("DROP TABLE IF EXISTS read"); onCreate(db) }
        override fun onDowngrade(db: SQLiteDatabase, old: Int, new: Int) = onUpgrade(db, old, new)
    }
    /** Kept in hand, because every search needs all of it. */
    private var held: HashMap<Long, Read>? = null
    private fun load() = held ?: HashMap<Long, Read>().also { to -> file.readableDatabase.rawQuery("SELECT note, stamp, vectors, each FROM read", null).use { c -> while (c.moveToNext()) { val all = c.getBlob(2); val each = c.getInt(3); to[c.getLong(0)] = Read(c.getLong(1), if (each == 0) emptyList() else List(all.size / each) { all.copyOfRange(it * each, (it + 1) * each) }) } }; held = to }

    override suspend fun all(): Map<Long, Read> = withContext(on.io) { synchronized(file) { HashMap(load()) } }
    override suspend fun stamps(): Map<Long, Long> = withContext(on.io) { synchronized(file) { load().mapValues { it.value.stamp } } }
    override suspend fun put(note: Long, read: Read) = withContext(on.io) { synchronized(file) {
        val each = read.vectors.firstOrNull()?.size ?: 0; val all = ByteArray(each * read.vectors.size); read.vectors.forEachIndexed { i, v -> v.copyInto(all, i * each) }
        file.writableDatabase.execSQL("INSERT OR REPLACE INTO read VALUES (?, ?, ?, ?)", arrayOf<Any>(note, read.stamp, all, each)); load()[note] = read
    } }
    override suspend fun remove(notes: Collection<Long>) = withContext(on.io) { synchronized(file) { val db = file.writableDatabase; db.beginTransaction(); try { for (n in notes) { db.execSQL("DELETE FROM read WHERE note = ?", arrayOf<Any>(n)); load().remove(n) }; db.setTransactionSuccessful() } finally { db.endTransaction() } } }
    override suspend fun clear() = withContext(on.io) { synchronized(file) { file.writableDatabase.execSQL("DELETE FROM read"); file.writableDatabase.execSQL("VACUUM"); held = null } }
    internal companion object { /** Changes with the model and with the way the entries are cut. */ const val VERSION = 1 }
}
