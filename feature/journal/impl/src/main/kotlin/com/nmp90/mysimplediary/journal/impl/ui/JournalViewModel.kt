package com.nmp90.mysimplediary.journal.impl.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import com.nmp90.mysimplediary.appearance.api.domain.House
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.journal.impl.domain.DayPart
import com.nmp90.mysimplediary.notes.api.domain.DayFacts
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.PinnedNote
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

@Immutable data class JournalState(
    val today: LocalDate, val part: DayPart = DayPart.Morning, val place: String = "hills", val trackers: List<Tracker> = emptyList(), val pinned: List<PinnedNote> = emptyList(), val soFar: List<EntryBrief> = emptyList(),
    /** The faces of the days before, by day. */
    val faces: Map<LocalDate, List<Shown>> = emptyMap(),
    /** There is nothing in the diary yet. */
    val first: Boolean = false,
)

sealed interface JournalItem { data class Day(val day: LocalDate) : JournalItem; data class Entry(val entry: EntryBrief) : JournalItem }

@OptIn(ExperimentalCoroutinesApi::class)
@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class JournalViewModel(notes: NotesRepository, facts: DayFacts, trackers: Trackers, house: House, private val photos: Photos, private val clock: DiaryClock) : ViewModel() {
    private val all = trackers.all.map { l -> l.associateBy { it.id } }.distinctUntilChanged()
    private val part: Flow<DayPart> = flow { while (true) { emit(DayPart.of(clock.now().toLocalDateTime(clock.zone()).hour)); delay(60_000) } }.distinctUntilChanged()

    /** "Today" changes at midnight, also while the screen is open. */
    private val ofToday = clock.days().flatMapLatest { today ->
        combine(notes.ofDay(today), facts.between(LocalDate(1, 1, 1), today.minus(1, DateTimeUnit.DAY)), all) { entries, days, who ->
            JournalState(today, soFar = entries.map { it.brief(who) }, faces = days.mapValues { (_, f) -> who.values.mapNotNull { t -> f.levels[t.id]?.let { Shown(t.name, t.character, t.tint, Trackers.level(it)) } } }.filterValues { it.isNotEmpty() }, first = entries.isEmpty() && days.isEmpty())
        }
    }
    val state: StateFlow<JournalState?> = combine(ofToday, part, house.place, trackers.mine, notes.pinned) { day, part, place, mine, pinned -> day.copy(part = part, place = place, trackers = mine, pinned = pinned, first = day.first && pinned.isEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val earlier: Flow<PagingData<JournalItem>> = combine(clock.days().flatMapLatest { notes.before(it) }.cachedIn(viewModelScope), all) { page, who -> byDay(page, who) }.cachedIn(viewModelScope)
    internal fun byDay(page: PagingData<Note>, who: Map<String, Tracker>): PagingData<JournalItem> = page.map { JournalItem.Entry(it.brief(who)) }.insertSeparators { a, b -> if (b != null && a?.entry?.day != b.entry.day) JournalItem.Day(b.entry.day) else null }

    private fun Note.brief(who: Map<String, Tracker>) = EntryBrief.of(id, day, time, text, track?.let { t -> who[t.tracker]?.let { Shown(it.name, it.character, it.tint, t.level) } }, tags, background, font, photos::path)
}
