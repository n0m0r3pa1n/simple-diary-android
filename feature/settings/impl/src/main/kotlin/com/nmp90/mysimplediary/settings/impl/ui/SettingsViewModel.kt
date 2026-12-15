package com.nmp90.mysimplediary.settings.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import com.nmp90.mysimplediary.settings.impl.domain.SettingsLine
import com.nmp90.mysimplediary.settings.impl.domain.SettingsList
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class SettingsViewModel(list: SettingsList) : ViewModel() {
    val groups: StateFlow<Map<SettingsGroup, List<SettingsLine>>> = list().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun switch(line: SettingsLine, on: Boolean) { (line.entry.action as? SettingsEntry.Action.Switch)?.let { viewModelScope.launch { withContext(NonCancellable) { it.set(on) } } } }
}
