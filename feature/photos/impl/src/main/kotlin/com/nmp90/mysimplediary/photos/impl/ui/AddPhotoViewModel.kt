package com.nmp90.mysimplediary.photos.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.photos.api.ui.AddPhotoKey
import com.nmp90.mysimplediary.photos.impl.domain.Camera
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

data class AddPhotoState(val busy: Boolean = false, val failed: Outcome.Reason? = null)

@AssistedInject
class AddPhotoViewModel(@Assisted private val key: AddPhotoKey, private val photos: Photos, private val camera: Camera) : ViewModel() {
    val state = MutableStateFlow(AddPhotoState())
    val canTake = camera.there
    fun film() = camera.film()
    fun add(address: String, then: () -> Unit) {
        if (state.value.busy) return; state.value = AddPhotoState(busy = true)
        viewModelScope.launch { when (val done = photos.add(address)) { is Outcome.Done -> { photos.hand(key.place, done.value); camera.clear(); then() }; is Outcome.Failed -> state.value = AddPhotoState(failed = done.reason) } }
    }
    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: AddPhotoKey): AddPhotoViewModel }
}
