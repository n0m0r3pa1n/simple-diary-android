package com.nmp90.mysimplediary.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.drive.Door
import com.nmp90.mysimplediary.drive.Drive
import com.nmp90.mysimplediary.drive.DriveFile
import java.io.File

/**
 * A folder on the phone in the place of Google Drive, which the tests can carry from one "phone" to another. `--es drive offline|closed|full|online` is what happens from now on:
 * no internet, the permission is taken back, there is no room, and everything is well again. `another` makes a new phone of this one, with the same Drive. `cut` breaks the internet after `left` more calls.
 */
class TestDrive(private val context: Context) : Drive {
    private val folder get() = File(context.getExternalFilesDir(null), "drive").apply { mkdirs() }
    private val how get() = book(context).getString("how", "online")
    private fun trouble(writing: Boolean): Outcome.Failed? = when (how) {
        "offline" -> Outcome.Failed(Outcome.Reason.NoConnection); "closed" -> Outcome.Failed(Outcome.Reason.NotAllowed); "full" -> if (writing) Outcome.Failed(Outcome.Reason.NoSpace) else null
        "cut" -> book(context).getInt("left", 0).let { left -> book(context).edit().putInt("left", left - 1).commit(); if (left <= 0) Outcome.Failed(Outcome.Reason.NoConnection) else null }
        else -> null
    }
    override suspend fun knock(from: Activity?): Door { if (how == "closed" && from != null) tell(context, "online"); return when (how) { "offline" -> Door.Closed(Outcome.Reason.NoConnection); "closed" -> Door.Closed(Outcome.Reason.NotAllowed); else -> Door.Open } }
    override suspend fun answered(data: Intent?) = true
    override suspend fun files(): Outcome<List<DriveFile>> = trouble(false) ?: Outcome.Done(folder.listFiles().orEmpty().filter { !it.name.endsWith(".half") }.map { DriveFile(it.name, it.length(), it.lastModified()) })
    override suspend fun read(file: DriveFile): Outcome<ByteArray> = trouble(false) ?: Outcome.Done(File(folder, file.name).readBytes())
    override suspend fun write(name: String, bytes: ByteArray): Outcome<Unit> = trouble(true) ?: run { val half = File(folder, "$name.half"); half.writeBytes(bytes); half.renameTo(File(folder, name)); Outcome.Done(Unit) }
    override suspend fun delete(file: DriveFile): Outcome<Unit> = trouble(false) ?: run { File(folder, file.name).delete(); Outcome.Done(Unit) }

    companion object {
        private fun book(context: Context) = context.getSharedPreferences("e2e-drive", Context.MODE_PRIVATE)
        fun tell(context: Context, what: String, left: Int = 4) {
            // A new phone with the same account: everything of the app goes, but for this folder, and the app is closed before it can write anything again.
            if (what == "another") { context.dataDir.listFiles().orEmpty().filter { it.name != "lib" }.forEach { it.deleteRecursively() }; android.os.Process.killProcess(android.os.Process.myPid()) }
            book(context).edit().putString("how", what).putInt("left", left).commit()
        }
    }
}
