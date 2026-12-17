package com.nmp90.mysimplediary.reminders.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import com.nmp90.mysimplediary.reminders.impl.domain.Nudge
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [allowed] is false when the person has told the phone to show nothing from the diary. */
data class RemindersState(val reminder: Reminder, val allowed: Boolean)

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class RemindersViewModel(private val reminders: Reminders, private val nudge: Nudge) : ViewModel() {
    private val allowed = MutableStateFlow(nudge.allowed)
    val state: StateFlow<RemindersState?> = combine(reminders.daily, allowed, ::RemindersState).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    /** The person may have been in the phone's settings meanwhile. */
    fun look() { allowed.value = nudge.allowed }
    /** Without a day left it is as good as off. */
    fun change(how: (Reminder) -> Reminder) { viewModelScope.launch { reminders.set(how(reminders.daily.first()).let { if (it.days.isEmpty()) it.copy(on = false, days = Reminder().days) else it }) } }
}
