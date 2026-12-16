package com.nmp90.mysimplediary.notes.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening
import com.nmp90.mysimplediary.notes.impl.domain.OutFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RescueState(val reason: Outcome.Reason = Outcome.Reason.Damaged, val trying: Boolean = false, val saved: Saved = Saved.No) { enum class Saved { No, Yes, Failed } }

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class RescueViewModel(private val opening: DiaryOpening, private val file: OutFile) : ViewModel() {
    private val saved = MutableStateFlow(RescueState.Saved.No)
    private val trying = MutableStateFlow(false)
    private var reason = Outcome.Reason.Damaged
    val state: StateFlow<RescueState> = combine(opening.state, trying, saved) { o, t, s -> if (o is DiaryOpening.State.Failed) reason = o.reason; RescueState(reason, t, s) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RescueState())

    fun tryAgain() { if (!trying.value) viewModelScope.launch { trying.value = true; try { opening.open() } finally { trying.value = false } } }

    /** [address] is where the person wants the file, or null when they changed their mind. */
    fun save(address: String?) { if (address != null) viewModelScope.launch {
        val done = when (val notes = opening.oldNotes()) { is Outcome.Done -> file.write(address, notes.value); is Outcome.Failed -> notes }
        saved.value = if (done is Outcome.Done) RescueState.Saved.Yes else RescueState.Saved.Failed
    } }
}
