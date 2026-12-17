package com.nmp90.mysimplediary.backup.impl.ui

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.backup.impl.domain.Backup
import com.nmp90.mysimplediary.backup.impl.domain.BackupState
import com.nmp90.mysimplediary.backup.impl.domain.Copy
import com.nmp90.mysimplediary.backup.impl.domain.Returned
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.drive.Door
import com.nmp90.mysimplediary.drive.Drive
import com.nmp90.mysimplediary.plus.api.domain.Plus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime

/** The steps of turning it on, and what can be opened once it is. */
enum class Step { Password, Words, Found, Home, Copies, Keys, NewPassword, NewWords }

/** A copy with the hour of this phone. */
data class Shown(val copy: Copy, val at: LocalDateTime)

data class BackupPage(val step: Step = Step.Home, val backup: BackupState = BackupState(), val last: LocalDateTime? = null, val today: LocalDate, val plus: Boolean = false, val words: List<String> = emptyList(), val busy: Boolean = false, val failed: Outcome.Reason? = null, val copies: List<Shown> = emptyList(), val done: Boolean = false)

/** Asks Google for the hidden folder. The screen that it may want to show is in [screens]. */
class Gate(private val drive: Drive) {
    private val waiting = Channel<IntentSender>(Channel.CONFLATED); private val answers = Channel<Boolean>(Channel.CONFLATED)
    val screens: Flow<IntentSender> = waiting.receiveAsFlow()
    /** Null when it is open. */
    suspend fun open(from: Activity?): Outcome.Reason? = when (val door = drive.knock(from)) { Door.Open -> null; is Door.Closed -> door.why; is Door.Ask -> { waiting.send(door.screen); if (answers.receive()) null else Outcome.Reason.NotAllowed } }
    suspend fun answered(data: Intent?) { answers.send(drive.answered(data)) }
}

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class BackupViewModel(private val backup: Backup, drive: Drive, plus: Plus, private val clock: DiaryClock, private val app: CoroutineScope) : ViewModel() {
    private data class Here(val step: Step? = null, val words: List<String> = emptyList(), val busy: Boolean = false, val failed: Outcome.Reason? = null, val copies: List<Shown> = emptyList(), val done: Boolean = false)
    private val here = MutableStateFlow(Here()); private var password = ""
    val gate = Gate(drive)

    val page: StateFlow<BackupPage?> = combine(here, backup.state, plus.active) { h, b, has ->
        BackupPage(h.step ?: if (b.on) Step.Home else Step.Password, b, b.last?.made?.toLocalDateTime(clock.zone()), clock.today(), has, h.words, h.busy || b.running, h.failed, h.copies, h.done)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun go(step: Step) = here.update { it.copy(step = step, failed = null, done = false, words = if (step == Step.NewWords) backup.newWords() else if (step == Step.Keys) backup.words.orEmpty() else it.words) }
    /** Goes one step back. False when there is none and the screen itself should close. */
    fun back(): Boolean { val to = when (here.value.step) { null, Step.Home, Step.Password -> return false; Step.Words, Step.Found -> Step.Password; Step.Copies, Step.Keys -> Step.Home; Step.NewPassword, Step.NewWords -> Step.Keys }; go(to); return true }

    /** Work goes on when the person leaves the screen; only the words about it stay here. */
    private fun work(what: suspend () -> Outcome.Reason?) { if (here.value.busy) return; here.update { it.copy(busy = true, failed = null, done = false) }; app.launch { val why = what(); here.update { it.copy(busy = false, failed = why) } } }
    private val Outcome<*>.why get() = (this as? Outcome.Failed)?.reason
    private fun shown(all: List<Copy>) = all.map { Shown(it, it.made.toLocalDateTime(clock.zone())) }

    /** The password is chosen. Before the words it is seen whether there are copies from another phone, so that they are not lost by mistake. */
    fun password(password: String, from: Activity?) = work { this.password = password
        gate.open(from) ?: when (val c = backup.copies()) { is Outcome.Failed -> c.reason; is Outcome.Done -> { here.update { it.copy(step = if (c.value.isEmpty()) Step.Words else Step.Found, words = backup.newWords(), copies = shown(c.value)) }; null } }
    }
    fun startOver() = go(Step.Words)
    fun turnOn() = work { val h = here.value; val why = backup.turnOn(password, h.words).why; if (backup.words != null) { password = ""; here.update { it.copy(step = Step.Home) } }; why }
    fun turnOff() = work { backup.turnOff().why.also { why -> if (why == null) here.update { it.copy(step = Step.Password) } } }

    fun send() = work { backup.now().why }
    /** The connection was taken away in the person's Google account, or never came back after a new phone. */
    fun connectAgain(from: Activity?) = work { gate.open(from) ?: backup.now().why }
    fun wifiOnly(on: Boolean) { viewModelScope.launch { backup.wifiOnly(on) } }

    fun copies() { go(Step.Copies); work { when (val c = backup.copies()) { is Outcome.Failed -> c.reason; is Outcome.Done -> { here.update { it.copy(copies = shown(c.value)) }; null } } } }
    fun bringBack(copy: Copy) = work { when (val r = backup.bringBack(copy, null)) { is Returned.Done -> { here.update { it.copy(done = true) }; null }; is Returned.Failed -> r.why; Returned.TooNew, Returned.WrongSecret -> Outcome.Reason.Damaged } }
    fun change(password: String) = work { backup.change(password = password).why.also { if (it == null) here.update { h -> h.copy(step = Step.Keys, done = true) } } }
    fun changeWords() = work { val words = here.value.words; backup.change(words = words).why.also { if (it == null) here.update { h -> h.copy(step = Step.Keys, done = true) } } }
}
