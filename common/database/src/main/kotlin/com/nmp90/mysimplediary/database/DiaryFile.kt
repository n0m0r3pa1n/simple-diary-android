package com.nmp90.mysimplediary.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.DiaryDispatchers
import kotlinx.datetime.toLocalDateTime
import java.io.File
import java.io.IOException
import kotlin.time.Instant

/**
 * The file with the diary, and the copy of it that is put aside before the old app's tables are changed.
 *
 * SQLite comes with the app and is not the phone's own. The phone's deletes a file it finds damaged; this one never does.
 */
class DiaryFile(private val context: Context, private val clock: DiaryClock, private val dispatchers: DiaryDispatchers, private val driver: SQLiteDriver = BundledSQLiteDriver()) {
    val file: File = context.getDatabasePath("notes.db")
    /** Outside the system's backup, which has little room. Kept at least until the next change of the tables. */
    val copy: File = File(context.noBackupFilesDir, "before-2.0/notes.db")

    fun database(): DiaryDatabase = Room.databaseBuilder(context, DiaryDatabase::class.java, file.path)
        .setDriver(Careful()).setQueryCoroutineContext(dispatchers.io).addMigrations(FromTheOldApp(clock::zone)).build()

    /** Whoever asks for the diary first, the copy is made before. */
    private inner class Careful : SQLiteDriver {
        @Volatile private var ready = false
        override fun open(fileName: String): SQLiteConnection { if (!ready) synchronized(this) { if (!ready) { putAside(); ready = true } }; return driver.open(fileName) }
    }

    private fun putAside() {
        if (!file.exists() || copy.exists() || headerVersion() > 1) return
        val half = File(copy.parentFile, "half").apply { deleteRecursively(); if (!mkdirs()) throw IOException("cannot make $this") }
        // Copied before anyone opens the file. The log beside it may hold the latest notes, or even all of them.
        for (part in listOf("", "-wal", "-shm").map { File(file.path + it) }.filter(File::exists)) part.copyTo(File(half, part.name))
        val whole = File(half, file.name)
        val old = driver.open(whole.path).use { c -> c.prepare("PRAGMA wal_checkpoint(TRUNCATE)").use { it.step() }; c.prepare("PRAGMA user_version").use { it.step(); it.getLong(0) == 1L } }
        // Only a whole copy gets the final name.
        if (old && !whole.renameTo(copy)) throw IOException("cannot name the copy")
        half.deleteRecursively(); if (!old) half.parentFile?.delete()
    }

    /** The version written at the start of the file, without opening it. While the log is not folded in, this may still say 0. */
    private fun headerVersion(): Int = file.inputStream().use { val h = ByteArray(64); if (it.read(h) < 64) 0 else java.nio.ByteBuffer.wrap(h).getInt(60) }

    /** Every old note as text, for when the diary cannot be opened. Reads the copy if there is one, and changes nothing. */
    fun oldNotesAsText(): String {
        val from = copy.takeIf(File::exists) ?: file; val zone = clock.zone()
        return driver.open(from.path).use { c ->
            c.prepare("SELECT date, text FROM notes WHERE trim(text, char(32, 9, 10, 13, 160)) != '' ORDER BY date").use { s ->
                buildString { while (s.step()) append("## ").append(Instant.fromEpochMilliseconds(s.getLong(0)).toLocalDateTime(zone).date).append("\n\n").append(s.getText(1).trim()).append("\n\n") }
            }
        }
    }
}
