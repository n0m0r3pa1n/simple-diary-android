package com.nmp90.mysimplediary.reminders.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import com.nmp90.mysimplediary.reminders.impl.domain.Nudge
import com.nmp90.mysimplediary.plus.api.domain.Plus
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
import kotlinx.datetime.LocalTime

/** [allowed] is false when the person has told the phone to show nothing from the diary. */
data class RemindersState(val all: List<Reminder>, val allowed: Boolean, val plus: Boolean = false)

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class RemindersViewModel(private val reminders: Reminders, private val nudge: Nudge, plus: Plus) : ViewModel() {
    private val allowed = MutableStateFlow(nudge.allowed)
    val state: StateFlow<RemindersState?> = combine(reminders.all, allowed, plus.active, ::RemindersState).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    /** The person may have been in the phone's settings meanwhile. */
    fun look() { allowed.value = nudge.allowed }
    /** Without a day left it is as good as off. */
    fun change(id: Int, how: (Reminder) -> Reminder) { viewModelScope.launch { val was = reminders.all.first().firstOrNull { it.id == id } ?: return@launch; reminders.set(how(was).let { if (it.days.isEmpty()) it.copy(on = false, days = Reminder().days) else it }) } }
    /** A new one is for the other end of the day. */
    fun add() { viewModelScope.launch { val all = reminders.all.first(); if (all.size < Reminder.MOST) reminders.set(Reminder(true, LocalTime(if (all.any { it.time.hour < 12 }) 14 else 8, 0), id = all.maxOf { it.id } + 1)) } }
    fun remove(id: Int) { viewModelScope.launch { reminders.remove(id) } }
}
