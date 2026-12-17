package com.nmp90.mysimplediary.backup.impl.data

import android.content.Context
import com.nmp90.mysimplediary.backup.impl.R
import com.nmp90.mysimplediary.backup.impl.domain.Backup
import com.nmp90.mysimplediary.backup.impl.domain.BackupState
import com.nmp90.mysimplediary.backup.impl.domain.Copy
import com.nmp90.mysimplediary.backup.impl.domain.DiaryCopy
import com.nmp90.mysimplediary.backup.impl.domain.Returned
import com.nmp90.mysimplediary.backup.impl.domain.Schedule
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.drive.Drive
import com.nmp90.mysimplediary.drive.DriveFile
import com.nmp90.mysimplediary.notes.api.domain.NotesArchive
import com.nmp90.mysimplediary.notes.api.domain.PhotosInUse
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.preferences.Preferences
import com.nmp90.mysimplediary.richtext.OwnFonts
import com.nmp90.mysimplediary.tracking.api.domain.TrackersArchive
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.time.Instant

@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class)
class DriveBackup(
    private val context: Context, private val drive: Drive, private val vault: Vault, private val notes: NotesArchive, private val trackers: TrackersArchive, private val inUse: PhotosInUse, private val photos: Photos,
    private val preferences: Preferences, private val plus: Plus, private val schedule: Schedule, private val clock: DiaryClock, private val dispatchers: DiaryDispatchers,
) : Backup {
    private val running = MutableStateFlow(false); private val one = Mutex()
    override val state: Flow<BackupState> = combine(vault.kept, running) { k, r -> if (k == null) BackupState(running = r) else BackupState(true, k.last, k.wifiOnly, r, k.problem) }
    override val words: List<String>? get() = vault.kept.value?.words

    private val list by lazy { context.resources.openRawResource(R.raw.backup_words).bufferedReader().use { it.readLines() }.filter(String::isNotBlank) }
    override fun newWords(): List<String> = List(KeyFile.WORDS) { list[java.security.SecureRandom().nextInt(list.size)] }

    private class Stop(val why: Outcome.Reason) : Exception()
    private fun <T> Outcome<T>.orStop(): T = when (this) { is Outcome.Done -> value; is Outcome.Failed -> throw Stop(reason) }
    /** One thing at a time, to its end, and away from the screen. */
    private suspend fun work(what: suspend () -> Unit): Outcome<Unit> = one.withLock { running.value = true; try { withContext(dispatchers.io) { what() }; Outcome.Done(Unit) } catch (e: Stop) { Outcome.Failed(e.why) } catch (_: IOException) { Outcome.Failed(Outcome.Reason.NoSpace) } finally { running.value = false } }

    override suspend fun turnOn(password: String, words: List<String>): Outcome<Unit> {
        val done = work {
            val key = Sealing.bytes(32); val doors = KeyFile.of(key, password, words, ROUNDS)
            for (f in drive.files().orStop()) drive.delete(f).orStop()
            drive.write(KEYS, doors.write()).orStop(); vault.put(Kept(key.hex(), words)); schedule.daily(wifiOnly = true)
        }
        return if (done is Outcome.Failed) done else now()
    }

    override suspend fun turnOff(): Outcome<Unit> = work { for (f in drive.files().orStop().sortedBy { it.name == KEYS }) drive.delete(f).orStop(); schedule.stop(); vault.put(null) }

    override suspend fun change(password: String?, words: List<String>?): Outcome<Unit> = work {
        val kept = vault.kept.value ?: throw Stop(Outcome.Reason.NotAllowed); val key = kept.key.unhex(); val file = drive.files().orStop().firstOrNull { it.name == KEYS } ?: throw Stop(Outcome.Reason.Damaged); val old = KeyFile.read(drive.read(file).orStop()) ?: throw Stop(Outcome.Reason.Damaged)
        val new = old.copy(password = password?.let { Locked.of(key, KeyFile.password(it), ROUNDS) } ?: old.password, words = words?.let { Locked.of(key, KeyFile.words(it.joinToString(" ")), ROUNDS) } ?: old.words)
        drive.write(KEYS, new.write()).orStop(); if (words != null) vault.update { it.copy(words = words) }
    }

    override suspend fun wifiOnly(on: Boolean) = withContext(dispatchers.io + NonCancellable) { vault.update { it.copy(wifiOnly = on) }; if (vault.kept.value != null) schedule.daily(on) }

    override suspend fun now(): Outcome<Unit> {
        if (vault.kept.value == null) return Outcome.Done(Unit)
        // Without Plus the copies stay and can be brought back; only new ones are not made.
        if (!plus.active.first()) return Outcome.Done(Unit)
        val done = work(::send); vault.update { it.copy(problem = (done as? Outcome.Failed)?.reason) }; return done
    }

    private suspend fun send() {
        val kept = vault.kept.value ?: return; val key = kept.key.unhex(); val there = drive.files().orStop(); val names = there.mapTo(HashSet()) { it.name }
        // Somebody has emptied the folder, or begun anew from another phone. Copies without their doors could never be opened.
        if (KEYS !in names) throw Stop(Outcome.Reason.Damaged)
        suspend fun seal(name: String, bytes: ByteArray) = drive.write(name, Sealing.seal(key, name, bytes)).orStop()
        val used = inUse.ids().filter { photos.path(it) != null }.sorted(); for (id in used) if ("photo-$id" !in names) seal("photo-$id", File(photos.path(id)!!).readBytes())
        val fonts = OwnFonts.files().sortedBy { it.name }; for (f in fonts) if ("font-${f.name}" !in names) seal("font-${f.name}", f.readBytes())

        val at = clock.now().toEpochMilliseconds(); val copy = DiaryCopy(made = at, notes = notes.read(), trackers = trackers.read(), settings = preferences.all().filterKeys { k -> PRIVATE.none(k::startsWith) }, photos = used, fonts = fonts.map { it.name })
        val written = copy.notes.count { it.deletedAt == null && (it.text.isNotBlank() || it.tracker != null) }; val mark = MessageDigest.getInstance("SHA-256").digest(Json.encodeToString(DiaryCopy.serializer(), copy.copy(made = 0)).encodeToByteArray()).hex()
        val name = if (mark == kept.mark && kept.name in names) kept.name else "$COPY$at-$written-${used.size}".also { seal(it, zip(Json.encodeToString(DiaryCopy.serializer(), copy).encodeToByteArray())) }

        // Last, when everything new is safely there.
        for (old in (there.filter { it.name.startsWith(COPY) }.map { it.name } + name).distinct().sortedByDescending { read(it)?.made }.drop(MOST)) there.firstOrNull { it.name == old }?.let { drive.delete(it).orStop() }
        val unused = HashMap<String, Int>()
        for (f in there) if (f.name.startsWith("photo-") && f.name.removePrefix("photo-") !in used) { val times = (kept.unused[f.name] ?: 0) + 1; if (times > MOST) drive.delete(f).orStop() else unused[f.name] = times }
        vault.update { it.copy(at = at, entries = written, photos = used.size, name = name, mark = mark, unused = unused) }
    }

    override suspend fun copies(): Outcome<List<Copy>> = when (val f = drive.files()) { is Outcome.Failed -> f; is Outcome.Done -> Outcome.Done(if (f.value.none { it.name == KEYS }) emptyList() else f.value.mapNotNull { read(it.name) }.sortedByDescending { it.made }) }
    private fun read(name: String): Copy? = NAME.matchEntire(name)?.destructured?.let { (at, entries, photos) -> Copy(Instant.fromEpochMilliseconds(at.toLongOrNull() ?: return null), entries.toIntOrNull() ?: return null, photos.toIntOrNull() ?: return null, name) }

    override suspend fun bringBack(copy: Copy, secret: String?, progress: (Float) -> Unit): Returned {
        var returned: Returned = Returned.Failed(Outcome.Reason.Damaged)
        val done = work { returned = fetch(copy, secret, progress) }
        return if (done is Outcome.Failed) Returned.Failed(done.reason) else returned
    }

    private suspend fun fetch(copy: Copy, secret: String?, progress: (Float) -> Unit): Returned {
        val there = drive.files().orStop().associateBy { it.name }; suspend fun get(name: String): ByteArray? = there[name]?.let { drive.read(it).orStop() }
        val known = vault.kept.value?.key?.unhex()
        val key = if (secret == null) known ?: return Returned.WrongSecret else (get(KEYS)?.let(KeyFile::read) ?: return Returned.Failed(Outcome.Reason.Damaged)).open(secret) ?: return Returned.WrongSecret
        val plain = Sealing.open(key, copy.name, get(copy.name) ?: return Returned.Failed(Outcome.Reason.Damaged)) ?: return Returned.Failed(Outcome.Reason.Damaged)
        val text = unzip(plain).decodeToString(); if ((runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonObject)?.get("version")?.toString()?.toIntOrNull().let { it != null && it > DiaryCopy.VERSION }) return Returned.TooNew
        val diary = runCatching { LENIENT.decodeFromString(DiaryCopy.serializer(), text) }.getOrNull() ?: return Returned.Failed(Outcome.Reason.Damaged); progress(.1f)

        // First the files, which nobody sees until an entry asks for them. If anything stops here, the diary is as it was, and the next try goes on from the same place.
        val photosToGet = diary.photos.filter { photos.path(it) == null }; val fontsHere = OwnFonts.files().mapTo(HashSet()) { it.name }; val fontsToGet = diary.fonts.filter { it !in fontsHere }; val steps = photosToGet.size + fontsToGet.size; var step = 0
        for (id in photosToGet) { get("photo-$id")?.let { Sealing.open(key, "photo-$id", it) }?.let { if (!photos.keep(id, it)) throw Stop(Outcome.Reason.NoSpace) }; progress(.1f + .8f * ++step / steps) }
        for (f in fontsToGet) { get("font-$f")?.let { Sealing.open(key, "font-$f", it) }?.let { OwnFonts.keep(f, it) }; progress(.1f + .8f * ++step / steps) }
        val added = withContext(NonCancellable) { trackers.merge(diary.trackers); notes.merge(diary.notes).also { preferences.fill(diary.settings.filterKeys { k -> PRIVATE.none(k::startsWith) }) } }; progress(1f)

        // From now on this phone goes on with the same copies. It may not know the words, only the key.
        if (known == null || !known.contentEquals(key)) { vault.put(Kept(key.hex(), secret?.let { KeyFile.words(it).split(' ') }?.takeIf { it.size == KeyFile.WORDS && it.all(list::contains) })); schedule.daily(wifiOnly = true) }
        return Returned.Done(added)
    }

    private fun zip(b: ByteArray) = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(b) } }.toByteArray()
    private fun unzip(b: ByteArray) = GZIPInputStream(b.inputStream()).use { it.readBytes() }
    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
    private fun String.unhex() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    internal companion object {
        const val KEYS = "keys.json"; const val COPY = "copy-"; const val MOST = 7
        /** As OWASP asks for this way of stretching. About a second on a phone, and a second for each guess of somebody else. */
        var ROUNDS = 600_000
        private val NAME = Regex("copy-(\\d+)-(\\d+)-(\\d+)"); private val LENIENT = Json { ignoreUnknownKeys = true }
        /** What belongs to this phone and not to the diary. */
        private val PRIVATE = listOf("plus.", "lock.", "backup.", "voice.", "ai.")
    }
}
