package com.nmp90.mysimplediary.database

import android.content.Context
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

/** The most important test of the whole project: nobody's old notes are lost. */
@RunWith(AndroidJUnit4::class)
class UpgradeFromTheOldAppTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = FakeClock()
    private val file = context.getDatabasePath("notes.db")
    private val copies = File(context.noBackupFilesDir, "before-2.0")
    private var open: DiaryDatabase? = null

    @Before fun clean() { file.parentFile!!.run { deleteRecursively(); mkdirs() }; copies.deleteRecursively() }
    @After fun close() { open?.close() }

    private fun put(sample: String) = javaClass.classLoader!!.getResourceAsStream("v1/$sample.db")!!.use { from -> file.outputStream().use { from.copyTo(it) } }
    private fun diary(driver: SQLiteDriver = BundledSQLiteDriver()) = DiaryFile(context, clock, DiaryDispatchers(), driver)
    private fun upgraded(driver: SQLiteDriver = BundledSQLiteDriver()): DiaryDatabase { open?.close(); return diary(driver).database().also { open = it } }
    private fun <T> read(from: File = file, sql: String, row: (androidx.sqlite.SQLiteStatement) -> T): List<T> = BundledSQLiteDriver().open(from.path).use { c -> c.prepare(sql).use { s -> buildList { while (s.step()) add(row(s)) } } }
    private fun old(from: File = file) = read(from, "SELECT id, text, date FROM notes ORDER BY id") { Triple(it.getLong(0), it.getText(1), it.getLong(2)) }

    @Test fun everyNoteOfEverySampleIsTheSame() = runBlocking<Unit> {
        for (sample in listOf("empty", "three_notes", "empty_daily_notes", "emoji_and_long", "five_thousand", "from_the_old_app")) {
            open?.close(); clean(); put(sample); val before = old()
            val db = upgraded(); assertWithMessage(sample).that(db.notes().rows()).isEqualTo(before.size); db.close()
            assertWithMessage(sample).that(old()).isEqualTo(before)
            assertWithMessage("$sample, the copy").that(old(File(copies, "notes.db"))).isEqualTo(before)
            assertWithMessage("$sample, uuids").that(read(sql = "SELECT COUNT(DISTINCT uuid) FROM notes WHERE length(uuid) = 32") { it.getLong(0).toInt() }.single()).isEqualTo(before.size)
            assertWithMessage("$sample, integrity").that(read(sql = "PRAGMA integrity_check") { it.getText(0) }).containsExactly("ok")
        }
    }

    @Test fun theDayAndTheHourAreThoseOfTheWall() = runBlocking<Unit> {
        put("three_notes"); upgraded().notes().rows()
        // Written at 18:30, at midnight sharp and at 09:05 in Greenwich; the person is in Sofia, three hours ahead in summer and two in winter.
        val rows = read(sql = "SELECT day, minute, updatedAt = date AND writtenAt = date FROM notes ORDER BY id") { Triple(it.getText(0), if (it.isNull(1)) null else it.getLong(1).toInt(), it.getLong(2) == 1L) }
        assertThat(rows).containsExactly(Triple("2019-06-01", 21 * 60 + 30, true), Triple("2019-06-02", 3 * 60, true), Triple("2026-12-13", 11 * 60 + 5, true)).inOrder()
    }

    @Test fun aDayPickedFromTheOldCalendarHasNoHour() = runBlocking<Unit> {
        clock.travelTo(TimeZone.UTC); put("three_notes"); upgraded().notes().rows()
        assertThat(read(sql = "SELECT day, minute IS NULL FROM notes ORDER BY id") { it.getText(0) to (it.getLong(1) == 1L) }).containsExactly("2019-06-01" to false, "2019-06-02" to true, "2026-12-13" to false).inOrder()
    }

    @Test fun theDayStaysWhenThePersonTravelsLater() = runBlocking<Unit> {
        put("three_notes"); upgraded().notes().rows(); val day = { read(sql = "SELECT day, minute FROM notes ORDER BY id") { it.getText(0) to it.getLong(1) } }; val home = day()
        clock.travelTo(TimeZone.of("Pacific/Auckland")); upgraded().notes().rows(); assertThat(day()).isEqualTo(home)
    }

    @Test fun theEmptyNotesAreKeptButNotShown() = runBlocking<Unit> {
        put("empty_daily_notes"); val notes = upgraded().notes()
        assertThat(notes.rows()).isEqualTo(31); assertThat(notes.count(null, "0000", "9999").first()).isEqualTo(10); assertThat(notes.leftEmpty(Long.MAX_VALUE)).isEmpty()
    }

    @Test fun oldNotesAreFoundByWord() = runBlocking<Unit> {
        put("three_notes"); val notes = upgraded().notes()
        suspend fun found(words: String) = notes.search(words, emptyList(), 0, null, true, emptyList(), false, "0000", "9999", 50).first().map { it.note.id }
        assertThat(found("\"първа*\"")).containsExactly(1L); assertThat(found("\"ХЛЯБ*\"")).containsExactly(2L); assertThat(found("\"english*\"")).containsExactly(3L)
    }

    @Test fun theLatestNotesInTheLogAreNotForgotten() = runBlocking<Unit> {
        // The old app was killed before its log was folded into the file, as Android often does.
        put("three_notes"); val c = BundledSQLiteDriver().open(file.path); c.execSQL("PRAGMA journal_mode=WAL"); c.execSQL("PRAGMA wal_autocheckpoint=0"); c.execSQL("INSERT INTO notes (text, date) VALUES ('last words', 1797300000000)")
        val saved = File(file.parentFile, "kept").apply { mkdirs() }; for (p in listOf("", "-wal")) File(file.path + p).copyTo(File(saved, file.name + p)); c.close(); for (f in saved.listFiles()!!) f.copyTo(File(file.parentFile, f.name), overwrite = true); File(file.path + "-shm").delete()
        assertThat(upgraded().notes().rows()).isEqualTo(4); assertThat(old(File(copies, "notes.db")).last().second).isEqualTo("last words")
    }

    @Test fun ifTheUpgradeBreaksHalfwayTheOldNotesAreUntouchedAndTheNextTrySucceeds() = runBlocking<Unit> {
        put("three_notes"); val before = old()
        for (step in listOf("ADD COLUMN level", "UPDATE notes SET uuid", "note_versions", "CREATE VIEW", "rebuild")) {
            val breaks = object : SQLiteDriver { val real = BundledSQLiteDriver(); override fun open(fileName: String): SQLiteConnection { val c = real.open(fileName); return object : SQLiteConnection by c { override fun prepare(sql: String) = if (step in sql) throw IOException("no space") else c.prepare(sql) } } }
            val failure = runCatching { upgraded(breaks).notes().rows() }.exceptionOrNull(); assertWithMessage(step).that(failure).isNotNull(); open?.close()
            assertWithMessage("$step, notes").that(old()).isEqualTo(before); assertWithMessage("$step, version").that(read(sql = "PRAGMA user_version") { it.getLong(0) }).containsExactly(1L)
        }
        assertThat(upgraded().notes().rows()).isEqualTo(3)
    }

    @Test fun withoutACopyNothingIsChanged() {
        put("three_notes"); val before = old(); copies.writeText("something stands in the way")
        assertThat(runCatching { runBlocking { upgraded().notes().rows() } }.exceptionOrNull()).isNotNull(); open?.close()
        assertThat(old()).isEqualTo(before); assertThat(read(sql = "PRAGMA user_version") { it.getLong(0) }).containsExactly(1L)
        // The same database object works as soon as the obstacle is gone, so "try again" needs no restart.
        val db = upgraded(); assertThat(runCatching { runBlocking { db.notes().rows() } }.isFailure).isTrue(); copies.delete(); assertThat(runBlocking { db.notes().rows() }).isEqualTo(3)
    }

    @Test fun aHalfMadeCopyIsNotTakenForAWholeOne() = runBlocking<Unit> {
        put("three_notes"); File(copies, "half").mkdirs(); File(copies, "half/notes.db").writeText("half")
        upgraded().notes().rows(); assertThat(old(File(copies, "notes.db"))).hasSize(3); assertThat(File(copies, "half").exists()).isFalse()
    }

    @Test fun theCopyIsMadeOnce() = runBlocking<Unit> { put("three_notes"); upgraded().notes().rows(); val at = File(copies, "notes.db").lastModified(); upgraded().notes().rows(); assertThat(File(copies, "notes.db").lastModified()).isEqualTo(at); assertThat(diary().copy.exists()).isTrue() }

    @Test fun aDamagedFileIsNeverDeleted() {
        file.writeBytes(ByteArray(8192) { 7 }); assertThat(runCatching { runBlocking { upgraded().notes().rows() } }.isFailure).isTrue(); assertThat(file.length()).isEqualTo(8192)
    }

    @Test fun theOldNotesCanBeReadAsTextWhateverHappens() = runBlocking<Unit> {
        put("three_notes"); assertThat(diary().oldNotesAsText()).isEqualTo("## 2019-06-01\n\n# Първи ден\nНаписах си **първата** бележка.\n\n## 2019-06-02\n\n- хляб\n- мляко\n\n## 2026-12-13\n\nSimple English note\n\n")
        upgraded().notes().rows(); open?.close(); file.writeText("gone"); assertThat(diary().oldNotesAsText()).contains("Simple English note")
    }

    @Test fun aNewPhoneStartsEmptyAndWithoutACopy() = runBlocking<Unit> { assertThat(upgraded().notes().rows()).isEqualTo(0); assertThat(copies.exists()).isFalse() }
}
