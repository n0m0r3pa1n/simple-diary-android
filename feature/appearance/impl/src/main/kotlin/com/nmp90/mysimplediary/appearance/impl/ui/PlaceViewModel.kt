package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.appearance.api.domain.House
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.plus.api.domain.Plus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [home] is where the house is now. It is never locked, so a place chosen with Plus stays when Plus ends. */
data class PlaceState(val home: Place, val plus: Boolean) { fun locked(place: Place) = !plus && place != Place.Hills && place != home }

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class PlaceViewModel(private val house: House, plus: Plus) : ViewModel() {
    val state: StateFlow<PlaceState?> = combine(house.place, plus.active) { id, has -> PlaceState(placeOf(id), has) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun move(place: Place) { viewModelScope.launch { house.move(place.id) } }
}

internal fun placeOf(id: String) = Place.entries.firstOrNull { it.id == id } ?: Place.Hills
