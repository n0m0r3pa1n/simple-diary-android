package com.nmp90.mysimplediary.backup.impl

import com.nmp90.mysimplediary.backup.impl.domain.Backup
import com.nmp90.mysimplediary.backup.impl.domain.BackupState
import com.nmp90.mysimplediary.backup.impl.domain.Copy
import com.nmp90.mysimplediary.backup.impl.domain.Returned
import com.nmp90.mysimplediary.base.Outcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Instant

val Eight = listOf("garden", "lamp", "river", "music", "maple", "snow", "harbor", "cat")
/** Copies of the evening of 13.12.2026 and of two days before. */
val Three = List(3) { Copy(Instant.parse("2026-12-${13 - it}T19:12:00Z"), 214 - it, 23, "copy-$it") }

class FakeBackup(on: Boolean = false, var there: List<Copy> = emptyList()) : Backup {
    override val state = MutableStateFlow(if (on) BackupState(true, Three[0]) else BackupState()); override var words: List<String>? = if (on) Eight else null; var trouble: Outcome.Reason? = null; val did = ArrayList<String>(); var secret = "правилна парола"
    private fun did(what: String): Outcome<Unit> { did += what; return trouble?.let { Outcome.Failed(it) } ?: Outcome.Done(Unit) }
    override fun newWords() = Eight
    override suspend fun turnOn(password: String, words: List<String>) = did("on $password").also { this.words = words; state.value = BackupState(true, if (trouble == null) Three[0] else null, problem = trouble) }
    override suspend fun turnOff() = did("off").also { if (trouble == null) { words = null; state.value = BackupState() } }
    override suspend fun change(password: String?, words: List<String>?) = did("change $password ${words?.size}")
    override suspend fun wifiOnly(on: Boolean) { did("wifi $on"); state.value = state.value.copy(wifiOnly = on) }
    override suspend fun now() = did("now").also { state.value = state.value.copy(problem = trouble) }
    override suspend fun copies(): Outcome<List<Copy>> = trouble?.let { Outcome.Failed(it) } ?: Outcome.Done(there)
    override suspend fun bringBack(copy: Copy, secret: String?, progress: (Float) -> Unit): Returned { did("bring ${copy.name}"); progress(.5f); return trouble?.let { Returned.Failed(it) } ?: if (secret != null && secret != this.secret && secret != Eight.joinToString(" ")) Returned.WrongSecret else Returned.Done(copy.entries) }
}
