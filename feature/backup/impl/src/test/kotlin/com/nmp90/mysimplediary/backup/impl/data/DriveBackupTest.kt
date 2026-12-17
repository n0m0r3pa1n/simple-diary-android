package com.nmp90.mysimplediary.backup.impl.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.backup.impl.FakeDrive
import com.nmp90.mysimplediary.backup.impl.FakeInUse
import com.nmp90.mysimplediary.backup.impl.FakeNotesArchive
import com.nmp90.mysimplediary.backup.impl.FakeSchedule
import com.nmp90.mysimplediary.backup.impl.FakeTrackersArchive
import com.nmp90.mysimplediary.backup.impl.archived
import com.nmp90.mysimplediary.backup.impl.domain.Copy
import com.nmp90.mysimplediary.backup.impl.domain.Returned
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.base.Outcome.Reason
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.richtext.OwnFonts
import com.nmp90.mysimplediary.tracking.api.domain.ArchivedTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.time.Duration.Companion.days

@RunWith(RobolectricTestRunner::class) @Config(sdk = [35]) @GraphicsMode(GraphicsMode.Mode.NATIVE)
class DriveBackupTest {
    private val context: Context = ApplicationProvider.getApplicationContext(); private val drive = FakeDrive(); private val clock = FakeClock(); private val rounds = DriveBackup.ROUNDS
    private val theme = Preference.text("look.theme", "sage"); private val plusHas = Preference.switch("plus.subscription", false)

    /** A phone with a diary of its own. All of them share one Google Drive. */
    private inner class Phone(vararg notes: String) {
        val notes = FakeNotesArchive(notes.map { archived(it) }); val trackers = FakeTrackersArchive(); val inUse = FakeInUse(); val photos = FakePhotos(); val preferences = InMemoryPreferences(); val plus = FakePlus(true); val schedule = FakeSchedule()
        private val home = File(context.cacheDir, "phone-${count++}").apply { mkdirs() }; val fonts = File(home, "fonts")
        private val own = object : android.content.ContextWrapper(context) { override fun getNoBackupFilesDir() = home; override fun getApplicationContext() = this }
        fun restarted() = DriveBackup(own, drive, Vault(own), this.notes, trackers, inUse, photos, preferences, plus, schedule, clock, DiaryDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined))
        var backup = restarted()
        suspend fun state() = backup.state.first()
        fun photo(id: String) { val f = File(home, "$id.jpg").apply { writeBytes(ByteArray(3_000) { (it * id.hashCode()).toByte() }) }; photos.paths += id to f.path; inUse.all += id }
    }
    private fun tomorrow() = clock.set((clock.now() + 1.days).toLocalDateTime(clock.zone()))
    private var count = 0; private val password = "дълга парола"; private val words = listOf("garden", "lamp", "river", "music", "maple", "snow", "harbor", "cat")
    private fun copies() = drive.all.keys.filter { it.startsWith("copy-") }
    private suspend fun DriveBackup.newest(): Copy = (copies() as Outcome.Done).value.first()
    private fun run(test: suspend () -> Unit) = runBlocking { test() }
    @Before fun quick() { DriveBackup.ROUNDS = 10 }
    @After fun end() { DriveBackup.ROUNDS = rounds }

    @Test fun `a whole diary goes to another phone and is the same there`() = run {
        val a = Phone("1", "2"); a.photo("p1"); a.trackers.all = listOf(ArchivedTracker("own-1", "Вода", "", "drop", 1, 0, true, 5)); a.preferences.set(theme, "rose"); a.preferences.set(plusHas, true); OwnFonts.keepIn(a.fonts); OwnFonts.keep("f1.100.Hand.font", ByteArray(50) { 7 })
        assertThat(a.backup.turnOn(password, words)).isEqualTo(Outcome.Done(Unit)); a.state().run { assertThat(on).isTrue(); assertThat(last!!.entries).isEqualTo(2); assertThat(last.photos).isEqualTo(1); assertThat(problem).isNull() }; assertThat(a.schedule.daily).isTrue()
        // Nothing in Drive can be read without the key.
        for ((name, bytes) in drive.all) assertWithMessage(name).that(bytes.decodeToString()).doesNotContain("запис"); assertThat(drive.all.keys).containsAtLeast("keys.json", "photo-p1", "font-f1.100.Hand.font")

        for (secret in listOf(password, "Garden Lamp River Music Maple Snow Harbor Cat")) {
            val b = Phone("3"); OwnFonts.keepIn(b.fonts); val steps = ArrayList<Float>(); val copy = b.backup.newest(); assertThat(copy.entries).isEqualTo(2); assertThat(b.backup.bringBack(copy, "не е тази")).isEqualTo(Returned.WrongSecret); assertThat(b.notes.merged).isEqualTo(0)
            assertThat(b.backup.bringBack(copy, secret) { steps += it }).isEqualTo(Returned.Done(2)); assertThat(steps).isInOrder(); assertThat(steps.last()).isEqualTo(1f)
            assertThat(b.notes.all.map { it.uuid }).containsExactly("3", "1", "2"); assertThat(b.trackers.all).isEqualTo(a.trackers.all); assertThat(b.photos.kept.getValue("p1")).isEqualTo(File(a.photos.paths.getValue("p1")).readBytes()); assertThat(OwnFonts.files().single().readBytes()).isEqualTo(ByteArray(50) { 7 })
            assertThat(b.preferences.watch(theme).first()).isEqualTo("rose"); assertThat(b.preferences.watch(plusHas).first()).isFalse(); assertThat(b.state().on).isTrue(); assertThat(b.backup.words).isEqualTo(if (secret == password) null else words)
        }
    }
    @Test fun `what was chosen on the new phone stays`() = run { val a = Phone("1"); a.preferences.set(theme, "rose"); a.backup.turnOn(password, words); val b = Phone(); b.preferences.set(theme, "dark"); b.backup.bringBack(b.backup.newest(), password); assertThat(b.preferences.watch(theme).first()).isEqualTo("dark") }
    @Test fun `only what is new is sent, and seven copies are kept`() = run {
        val a = Phone("1"); a.photo("p1"); a.backup.turnOn(password, words); val first = copies().single(); drive.calls.clear(); tomorrow(); assertThat(a.backup.now()).isEqualTo(Outcome.Done(Unit)); assertThat(drive.calls).containsExactly("list"); assertThat(a.state().last!!.made).isEqualTo(clock.now())
        for (i in 2..9) { tomorrow(); a.notes.all += archived("$i"); a.backup.now() }; assertThat(drive.calls.none { it.startsWith("write photo") }).isTrue(); assertThat(copies()).hasSize(7); assertThat(copies()).doesNotContain(first); assertThat(a.backup.newest().entries).isEqualTo(9)
    }
    @Test fun `a photo that no copy needs any more goes away after the copies that needed it`() = run { val a = Phone("1"); a.photo("p1"); a.backup.turnOn(password, words); a.inUse.all = emptySet(); for (i in 2..8) { tomorrow(); a.notes.all += archived("$i"); a.backup.now(); assertWithMessage("$i").that(drive.all).containsKey("photo-p1") }; a.backup.now(); assertThat(drive.all).doesNotContainKey("photo-p1") }
    @Test fun `trouble is said, kept for later and passes`() = run {
        val a = Phone("1"); a.backup.turnOn(password, words); val before = a.state().last; a.notes.all += archived("2")
        for (r in listOf(Reason.NoConnection, Reason.NotAllowed)) { drive.trouble = r; assertThat(a.backup.now()).isEqualTo(Outcome.Failed(r)); a.state().run { assertThat(problem).isEqualTo(r); assertThat(last).isEqualTo(before); assertThat(running).isFalse() } }
        drive.trouble = null; drive.full = true; assertThat(a.backup.now()).isEqualTo(Outcome.Failed(Reason.NoSpace)); a.backup = a.restarted(); assertThat(a.state().problem).isEqualTo(Reason.NoSpace); drive.full = false; a.backup.now(); assertThat(a.state().problem).isNull(); assertThat(a.state().last!!.entries).isEqualTo(2)
    }
    @Test fun `a restore that is cut off anywhere changes nothing in the diary and can be tried again`() = run {
        val a = Phone("1", "2"); a.photo("p1"); a.photo("p2"); a.backup.turnOn(password, words); var cuts = 0
        for (calls in 0..20) { val b = Phone(); val copy = a.backup.newest(); drive.left = calls; val r = b.backup.bringBack(copy, password); drive.left = Int.MAX_VALUE; drive.trouble = null; if (r is Returned.Done) break; cuts++; assertThat(r).isEqualTo(Returned.Failed(Reason.NoConnection)); assertThat(b.notes.merged).isEqualTo(0); assertThat(b.state().on).isFalse(); assertThat(b.backup.bringBack(copy, password)).isEqualTo(Returned.Done(2)) }
        assertThat(cuts).isAtLeast(4); val full = Phone(); full.photos.full = true; assertThat(full.backup.bringBack(a.backup.newest(), password)).isEqualTo(Returned.Failed(Reason.NoSpace)); assertThat(full.notes.merged).isEqualTo(0)
    }
    @Test fun `a spoiled or a newer copy is refused`() = run {
        val a = Phone("1"); a.backup.turnOn(password, words); val copy = a.backup.newest(); val good = drive.all.getValue(copy.name); drive.all[copy.name] = good.copyOf().also { it[good.size / 2]++ }; assertThat(Phone().backup.bringBack(copy, password)).isEqualTo(Returned.Failed(Reason.Damaged))
        val key = KeyFile.read(drive.all.getValue("keys.json"))!!.open(password)!!; fun put(json: String) { drive.all[copy.name] = Sealing.seal(key, copy.name, java.io.ByteArrayOutputStream().also { o -> java.util.zip.GZIPOutputStream(o).use { it.write(json.encodeToByteArray()) } }.toByteArray()) }
        put("""{"version":2,"something":"else"}"""); assertThat(Phone().backup.bringBack(copy, password)).isEqualTo(Returned.TooNew); put("""{"version":1}"""); assertThat(Phone().backup.bringBack(copy, password)).isEqualTo(Returned.Failed(Reason.Damaged))
        put("""{"version":1,"made":1,"notes":[],"trackers":[],"settings":{},"photos":["lost"],"fonts":[],"later":"unknown"}"""); assertThat(Phone().backup.bringBack(copy, password)).isEqualTo(Returned.Done(0))
        drive.all.remove("keys.json"); assertThat(Phone().backup.copies()).isEqualTo(Outcome.Done(emptyList<Copy>())); assertThat(a.backup.now()).isEqualTo(Outcome.Failed(Reason.Damaged))
    }
    @Test fun `a new password and new words open the old copies`() = run {
        val a = Phone("1"); a.backup.turnOn(password, words); val copy = a.backup.newest(); val fresh = a.backup.newWords(); assertThat(fresh).hasSize(8); assertThat(a.backup.change(password = "друга парола!")).isEqualTo(Outcome.Done(Unit)); assertThat(Phone().backup.bringBack(copy, password)).isEqualTo(Returned.WrongSecret); assertThat(Phone().backup.bringBack(copy, "друга парола!")).isEqualTo(Returned.Done(1)); assertThat(Phone().backup.bringBack(copy, words.joinToString(" "))).isEqualTo(Returned.Done(1))
        a.backup.change(words = fresh); assertThat(a.backup.words).isEqualTo(fresh); assertThat(Phone().backup.bringBack(copy, words.joinToString(" "))).isEqualTo(Returned.WrongSecret); assertThat(Phone().backup.bringBack(copy, fresh.joinToString(" "))).isEqualTo(Returned.Done(1)); assertThat(a.backup.bringBack(copy, null)).isEqualTo(Returned.Done(0)); assertThat(Phone().backup.bringBack(copy, null)).isEqualTo(Returned.WrongSecret)
    }
    @Test fun `turning it off leaves nothing in Drive and everything on the phone`() = run { val a = Phone("1"); a.backup.turnOn(password, words); a.backup.wifiOnly(false); assertThat(a.schedule.daily).isFalse(); assertThat(a.state().wifiOnly).isFalse(); drive.trouble = Reason.NoConnection; assertThat(a.backup.turnOff()).isEqualTo(Outcome.Failed(Reason.NoConnection)); assertThat(a.state().on).isTrue(); drive.trouble = null; a.backup.turnOff(); assertThat(drive.all).isEmpty(); assertThat(a.state().on).isFalse(); assertThat(a.schedule.daily).isNull(); assertThat(a.notes.all).hasSize(1); assertThat(a.backup.now()).isEqualTo(Outcome.Done(Unit)); assertThat(drive.all).isEmpty(); assertThat(a.backup.change(password)).isEqualTo(Outcome.Failed(Reason.NotAllowed)) }
    @Test fun `without Plus no new copies are made and the old ones still come back`() = run { val a = Phone("1"); a.backup.turnOn(password, words); a.plus.active.value = false; a.notes.all += archived("2"); a.backup.now(); assertThat(copies()).hasSize(1); val b = Phone(); b.plus.active.value = false; assertThat(b.backup.bringBack(b.backup.newest(), password)).isEqualTo(Returned.Done(1)) }
    @Test fun `beginning anew deletes copies that nobody could open`() = run { Phone("1").backup.turnOn(password, words); val b = Phone("2"); tomorrow(); b.backup.turnOn("съвсем нова парола", b.backup.newWords()); assertThat(copies()).hasSize(1); assertThat(Phone().backup.bringBack(b.backup.newest(), password)).isEqualTo(Returned.WrongSecret) }
}
