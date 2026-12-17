package com.nmp90.mysimplediary.drive

import android.app.Activity
import android.content.IntentSender
import com.nmp90.mysimplediary.base.Outcome

/** A file in the hidden folder that only this app sees. [made] is in milliseconds. */
data class DriveFile(val name: String, val size: Long, val made: Long, val id: String = name)

/** What came of asking for the folder. */
sealed interface Door {
    data object Open : Door
    /** The person has to say yes on a screen of Google, started with this. Its answer goes to [Drive.answered]. */
    class Ask(val screen: IntentSender) : Door
    data class Closed(val why: Outcome.Reason) : Door
}

/**
 * The hidden folder of this app in the person's own Google Drive. Nothing else of theirs can be seen from here.
 * Everything fails with NoConnection, NotAllowed when the permission is gone, NoSpace when their Drive is full, or Damaged when the answer makes no sense.
 */
interface Drive {
    /** Asks for the folder. Without a screen to ask from, [from] is null and Ask means that the permission is gone. */
    suspend fun knock(from: Activity? = null): Door
    /** True when the person said yes. */
    suspend fun answered(data: android.content.Intent?): Boolean
    suspend fun files(): Outcome<List<DriveFile>>
    suspend fun read(file: DriveFile): Outcome<ByteArray>
    /** A file with the same name is replaced only once the new one is whole. */
    suspend fun write(name: String, bytes: ByteArray): Outcome<Unit>
    suspend fun delete(file: DriveFile): Outcome<Unit>
}
