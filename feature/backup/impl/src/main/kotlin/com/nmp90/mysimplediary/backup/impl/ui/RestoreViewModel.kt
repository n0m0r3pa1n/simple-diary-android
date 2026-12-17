package com.nmp90.mysimplediary.backup.impl.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.backup.impl.domain.Backup
import com.nmp90.mysimplediary.backup.impl.domain.Copy
import com.nmp90.mysimplediary.backup.impl.domain.Returned
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.drive.Drive
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime

/** [copies] is null until the folder was looked into. [progress] is null while nothing is being brought. [entries] is there when it is over. */
data class RestoreState(val today: LocalDate, val copies: List<Shown>? = null, val chosen: String? = null, val busy: Boolean = false, val progress: Float? = null, val wrong: Boolean = false, val tooNew: Boolean = false, val failed: Outcome.Reason? = null, val entries: Int? = null)

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class RestoreViewModel(private val backup: Backup, drive: Drive, private val clock: DiaryClock) : ViewModel() {
    private val here = MutableStateFlow(RestoreState(clock.today()))
    val state: StateFlow<RestoreState> = here.asStateFlow()
    val gate = Gate(drive)

    fun look(from: Activity?) = work { gate.open(from)?.let { why -> here.update { it.copy(failed = why) }; return@work }
        when (val c = backup.copies()) { is Outcome.Failed -> here.update { it.copy(failed = c.reason) }; is Outcome.Done -> here.update { it.copy(copies = c.value.map { one -> Shown(one, one.made.toLocalDateTime(clock.zone())) }, chosen = c.value.firstOrNull()?.name) } }
    }
    fun choose(copy: Copy) = here.update { it.copy(chosen = copy.name) }
    fun bring(secret: String) = work { val copy = here.value.run { copies.orEmpty().firstOrNull { it.copy.name == chosen } }?.copy ?: return@work; here.update { it.copy(progress = 0f) }
        val r = backup.bringBack(copy, secret) { p -> here.update { it.copy(progress = p) } }
        here.update { s -> s.copy(progress = null).let { when (r) { is Returned.Done -> it.copy(entries = r.entries); Returned.WrongSecret -> it.copy(wrong = true); Returned.TooNew -> it.copy(tooNew = true); is Returned.Failed -> it.copy(failed = r.why) } } }
    }
    private fun work(what: suspend () -> Unit) { if (here.value.busy) return; here.update { it.copy(busy = true, wrong = false, tooNew = false, failed = null) }; viewModelScope.launch { what(); here.update { it.copy(busy = false) } } }
}
