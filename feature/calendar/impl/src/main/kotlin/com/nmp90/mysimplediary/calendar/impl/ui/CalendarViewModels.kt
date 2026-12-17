package com.nmp90.mysimplediary.calendar.impl.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.calendar.api.ui.DayKey
import com.nmp90.mysimplediary.notes.api.domain.DayFact
import com.nmp90.mysimplediary.notes.api.domain.DayFacts
import com.nmp90.mysimplediary.notes.api.domain.Memories
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** The faces of one day: what was marked, each with the average of that day. */
internal fun facesOf(fact: DayFact?, who: Collection<Tracker>): List<Shown> = who.mapNotNull { t -> fact?.levels?.get(t.id)?.let { Shown(t.name, t.character, t.tint, Trackers.level(it)) } }
internal fun Note.brief(who: List<Tracker>, photos: Photos) = EntryBrief.of(id, day, time, text, track?.let { t -> who.firstOrNull { it.id == t.tracker }?.let { Shown(it.name, it.character, it.tint, t.level) } }, tags, background, font, photos::path)
internal fun monthOf(day: LocalDate) = LocalDate(day.year, day.month, 1)

@Immutable data class CalendarState(
    val today: LocalDate, val month: LocalDate, val chosen: LocalDate, val trackers: List<Tracker> = emptyList(), val tracker: String? = null,
    /** How many entries each day has, and how it was by the chosen tracker: 1 to 5, or nothing when it was not marked. */
    val days: Map<LocalDate, Pair<Int, Int?>> = emptyMap(), val entries: List<EntryBrief> = emptyList(),
    /** How many entries there are from this date in other years, and whether they can be opened together. */
    val memories: Int = 0, val plus: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class CalendarViewModel(private val notes: NotesRepository, private val facts: DayFacts, trackers: Trackers, private val photos: Photos, memories: Memories, plus: Plus, private val clock: DiaryClock) : ViewModel() {
    private data class Choice(val month: LocalDate? = null, val day: LocalDate? = null, val tracker: String? = null)
    private val choice = MutableStateFlow(Choice())

    private val past = combine(clock.days().flatMapLatest { memories.of(it) }, plus.active) { l, has -> l.size to has }

    val state: StateFlow<CalendarState?> = combine(clock.days(), choice) { today, c -> today to c }.flatMapLatest { (today, c) ->
        val month = c.month ?: monthOf(today); val day = c.day ?: today
        combine(facts.between(month, month.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)), notes.ofDay(day), trackers.mine, trackers.all, past) { inMonth, entries, mine, all, (memories, has) ->
            val by = mine.firstOrNull { it.id == c.tracker }?.id ?: mine.firstOrNull()?.id
            CalendarState(today, month, day, mine, by, inMonth.mapValues { (_, f) -> f.notes to by?.let { f.levels[it] }?.let(Trackers::level) }, entries.map { it.brief(all, photos) }, memories, has)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** A month that has not begun cannot be opened. */
    fun go(months: Int) { val now = monthOf(clock.today()); choice.update { c -> c.copy(month = (c.month ?: now).plus(months, DateTimeUnit.MONTH).coerceAtMost(now)) } }
    fun choose(day: LocalDate) { if (day <= clock.today()) choice.update { it.copy(day = day, month = monthOf(day)) } }
    fun colorBy(tracker: String) = choice.update { it.copy(tracker = tracker) }
}

@Immutable data class DayState(val day: LocalDate, val today: LocalDate, val faces: List<Shown> = emptyList(), val entries: List<EntryBrief> = emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
@AssistedInject
class DayViewModel(@Assisted private val key: DayKey, notes: NotesRepository, facts: DayFacts, trackers: Trackers, photos: Photos, private val clock: DiaryClock) : ViewModel() {
    private val day = MutableStateFlow(key.day)
    val state: StateFlow<DayState?> = day.flatMapLatest { d -> combine(clock.days(), facts.between(d, d), notes.ofDay(d), trackers.all) { today, f, entries, all -> DayState(d, today, facesOf(f[d], all), entries.map { it.brief(all, photos) }) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun go(days: Int) = day.update { it.plus(days, DateTimeUnit.DAY).coerceAtMost(clock.today()) }
    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: DayKey): DayViewModel }
}
