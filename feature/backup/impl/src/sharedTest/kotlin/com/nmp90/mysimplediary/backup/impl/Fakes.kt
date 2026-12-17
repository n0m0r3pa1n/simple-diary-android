package com.nmp90.mysimplediary.backup.impl

import android.app.Activity
import android.content.Intent
import com.nmp90.mysimplediary.backup.impl.domain.Schedule
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.drive.Door
import com.nmp90.mysimplediary.drive.Drive
import com.nmp90.mysimplediary.drive.DriveFile
import com.nmp90.mysimplediary.notes.api.domain.ArchivedNote
import com.nmp90.mysimplediary.notes.api.domain.NotesArchive
import com.nmp90.mysimplediary.notes.api.domain.PhotosInUse
import com.nmp90.mysimplediary.tracking.api.domain.ArchivedTracker
import com.nmp90.mysimplediary.tracking.api.domain.TrackersArchive

/** A folder in memory. After [left] more calls the internet is gone. */
class FakeDrive(val all: MutableMap<String, ByteArray> = LinkedHashMap()) : Drive {
    var trouble: Outcome.Reason? = null; var full = false; var left = Int.MAX_VALUE; var door: Door = Door.Open; val calls = ArrayList<String>()
    private fun bad(call: String): Outcome.Failed? { calls += call; if (left-- <= 0) trouble = Outcome.Reason.NoConnection; return trouble?.let { Outcome.Failed(it) } }
    override suspend fun knock(from: Activity?) = door
    override suspend fun answered(data: Intent?) = true
    override suspend fun files(): Outcome<List<DriveFile>> = bad("list") ?: Outcome.Done(all.map { (n, b) -> DriveFile(n, b.size.toLong(), 0) })
    override suspend fun read(file: DriveFile): Outcome<ByteArray> = bad("read ${file.name}") ?: Outcome.Done(all.getValue(file.name))
    override suspend fun write(name: String, bytes: ByteArray): Outcome<Unit> = bad("write $name") ?: if (full) Outcome.Failed(Outcome.Reason.NoSpace) else { all[name] = bytes; Outcome.Done(Unit) }
    override suspend fun delete(file: DriveFile): Outcome<Unit> = bad("delete ${file.name}") ?: run { all -= file.name; Outcome.Done(Unit) }
}
class FakeNotesArchive(var all: List<ArchivedNote> = emptyList()) : NotesArchive { var merged = 0; override suspend fun read() = all; override suspend fun merge(notes: List<ArchivedNote>): Int { merged++; val new = notes.filter { n -> all.none { it.uuid == n.uuid } }; all = all + new; return new.size } }
class FakeTrackersArchive(var all: List<ArchivedTracker> = emptyList()) : TrackersArchive { override suspend fun read() = all; override suspend fun merge(trackers: List<ArchivedTracker>) { all = (all + trackers).distinctBy { it.id } } }
class FakeInUse(var all: Set<String> = emptySet()) : PhotosInUse { override suspend fun ids() = all }
class FakeSchedule : Schedule { var daily: Boolean? = null; override fun daily(wifiOnly: Boolean) { daily = wifiOnly }; override fun stop() { daily = null } }
fun archived(uuid: String, text: String = "запис $uuid", at: Long = 1) = ArchivedNote(uuid, text, at, "2026-12-13", 600, at, at)
