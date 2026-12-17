package com.nmp90.mysimplediary.backup.impl.domain

import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.api.domain.ArchivedNote
import com.nmp90.mysimplediary.tracking.api.domain.ArchivedTracker
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** The whole diary as it is put into one copy. The photos and the fonts are files of their own beside it, so that only new ones are sent. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable data class DiaryCopy(@EncodeDefault val version: Int = VERSION, val made: Long, val notes: List<ArchivedNote>, val trackers: List<ArchivedTracker>, val settings: Map<String, String>, val photos: List<String>, val fonts: List<String>) {
    companion object { const val VERSION = 1 }
}

/** A copy in Drive as its name tells it, before it is opened. */
data class Copy(val made: Instant, val entries: Int, val photos: Int, val name: String)

/** [last] is when the diary and its copy were last the same. [problem] is why the newest try did not go through. */
data class BackupState(val on: Boolean = false, val last: Copy? = null, val wifiOnly: Boolean = true, val running: Boolean = false, val problem: Outcome.Reason? = null)

sealed interface Returned {
    /** [entries] is how many were added or made newer. */
    data class Done(val entries: Int) : Returned
    data object WrongSecret : Returned
    /** Made by a newer version of the diary, which this one would not understand. */
    data object TooNew : Returned
    data class Failed(val why: Outcome.Reason) : Returned
}

/** Keeps locked copies of the diary in the person's own Google Drive, and brings them back. */
interface Backup {
    val state: Flow<BackupState>
    /** The spare words, or null when this phone only knows the key. */
    val words: List<String>?
    fun newWords(): List<String>

    /** With a new key. Copies that were there before can no longer be opened, so they are deleted. */
    suspend fun turnOn(password: String, words: List<String>): Outcome<Unit>
    /** Deletes the copies in Drive as well. The diary on the phone is not touched. */
    suspend fun turnOff(): Outcome<Unit>
    /** The same key gets a new password, or new words. The copies stay as they are. */
    suspend fun change(password: String? = null, words: List<String>? = null): Outcome<Unit>
    suspend fun wifiOnly(on: Boolean)
    /** Sends what is new. Does nothing when it is off. */
    suspend fun now(): Outcome<Unit>

    /** The newest first. */
    suspend fun copies(): Outcome<List<Copy>>
    /** [secret] is the password or the eight words. Entries are added, and of two the newer wins; a stopped attempt changes nothing. [progress] goes from 0 to 1. */
    suspend fun bringBack(copy: Copy, secret: String?, progress: (Float) -> Unit = {}): Returned
}

/** When the phone makes a copy by itself. */
interface Schedule { fun daily(wifiOnly: Boolean); fun stop() }

object Passwords { const val SHORTEST = 10; fun goodEnough(password: String) = password.trim().length >= SHORTEST }
