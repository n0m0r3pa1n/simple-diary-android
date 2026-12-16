package com.nmp90.mysimplediary.tracking.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.appearance.api.domain.Letters
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.tracking.api.ui.OwnTrackerKey
import com.nmp90.mysimplediary.tracking.api.ui.TrackKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Marks one thing once. [name] makes a second press on "Save" the same entry. */
@AssistedInject
class MarkViewModel(@Assisted private val key: TrackKey, @Assisted private val name: String, trackers: Trackers, private val notes: NotesRepository, private val letters: Letters, private val clock: DiaryClock) : ViewModel() {
    val tracker: StateFlow<Tracker?> = trackers.all.map { all -> all.firstOrNull { it.id == key.tracker } }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    /** Null for today. */
    val day = key.day?.takeIf { it < clock.today() }
    /** Both the face and the words are optional, but not at the same time. */
    fun save(level: Int?, words: String, then: () -> Unit) { viewModelScope.launch {
        notes.save(NoteDraft(day = day, text = words.trim(), track = level?.let { Track(key.tracker, it) }, uuid = name, font = letters.forNewEntries.first())); then()
    } }
    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: TrackKey, name: String): MarkViewModel }
}

data class TrackersState(val mine: List<Tracker>, val more: List<Tracker>) { val full get() = mine.size >= Trackers.MAX }

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class TrackersViewModel(private val trackers: Trackers) : ViewModel() {
    val state: StateFlow<TrackersState?> = combine(trackers.mine, trackers.all) { mine, all -> TrackersState(mine, all.filter { it !in mine }) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun start(id: String) { viewModelScope.launch { trackers.start(id) } }
    fun stop(id: String) { viewModelScope.launch { trackers.stop(id) } }
    fun move(id: String, place: Int) { viewModelScope.launch { trackers.move(id, place) } }
}

/** [taken] are the names of all the others. */
data class OwnState(val old: Tracker?, val taken: List<Words>)

@AssistedInject
class OwnTrackerViewModel(@Assisted private val key: OwnTrackerKey, private val trackers: Trackers) : ViewModel() {
    val state: StateFlow<OwnState?> = trackers.all.map { all -> OwnState(all.firstOrNull { it.id == key.id }, all.filter { it.id != key.id }.map { it.name }) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun make(name: String, character: String, tint: Int, then: () -> Unit) { viewModelScope.launch { if (trackers.make(name, character, tint, key.id) != null) then() } }
    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: OwnTrackerKey): OwnTrackerViewModel }
}
