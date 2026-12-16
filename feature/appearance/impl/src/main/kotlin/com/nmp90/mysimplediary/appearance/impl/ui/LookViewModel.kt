package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.appearance.api.domain.Appearance
import com.nmp90.mysimplediary.appearance.api.domain.House
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.art.Place
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class LookViewModel(private val appearance: Appearance, house: House) : ViewModel() {
    val place: StateFlow<Place> = house.place.map(::placeOf).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Place.Hills)

    /** Null until the saved choice is read, so that another one is never shown for a moment. */
    val look: StateFlow<Look?> = appearance.look.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun palette(palette: LookPalette) = change { it.copy(palette = palette, wallpaper = false) }
    fun mode(mode: LookMode) = change { it.copy(mode = mode) }
    fun wallpaper(on: Boolean) = change { it.copy(wallpaper = on) }
    fun finish() { viewModelScope.launch { appearance.finishChoosing() } }
    private fun change(change: (Look) -> Look) { viewModelScope.launch { appearance.change(change) } }
}
