package com.nmp90.mysimplediary.insights.impl.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.insights.api.domain.Reviews
import com.nmp90.mysimplediary.insights.api.domain.Span
import com.nmp90.mysimplediary.insights.api.ui.FindingDaysKey
import com.nmp90.mysimplediary.insights.impl.domain.Count
import com.nmp90.mysimplediary.insights.impl.domain.Diary
import com.nmp90.mysimplediary.insights.impl.domain.Finding
import com.nmp90.mysimplediary.insights.impl.domain.Findings
import com.nmp90.mysimplediary.insights.impl.domain.Hidden
import com.nmp90.mysimplediary.insights.impl.domain.Numbers
import com.nmp90.mysimplediary.notes.api.domain.WholeDiary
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

@Immutable data class InsightsState(
    val today: LocalDate, val numbers: Numbers, val trackers: List<Tracker> = emptyList(), val tracker: Tracker? = null, val faces: List<Int> = List(5) { 0 }, val chart: List<Pair<LocalDate, Double?>> = emptyList(), val mostly: Int? = null,
    /** How many days have a feeling at all. [findings] need [Findings.ENOUGH] of them before there is anything to say. */
    val marked: Int = 0, val findings: List<Finding> = emptyList(), val review: Review? = null, val plus: Boolean = false,
) { val missing: Int get() = (Findings.ENOUGH - marked).coerceAtLeast(0) }

@OptIn(ExperimentalCoroutinesApi::class)
@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class InsightsViewModel(diary: WholeDiary, trackers: Trackers, hidden: Hidden, reviews: Reviews, plus: Plus, clock: DiaryClock, dispatchers: DiaryDispatchers) : ViewModel() {
    private val chosen = MutableStateFlow<String?>(null)
    private val counted = combine(diary.all, clock.days(), ::Diary).flowOn(dispatchers.work)
    private val review = combine(plus.active, clock.days()) { has, today -> today.takeIf { has } }.flatMapLatest { if (it == null) flowOf(null) else reviews.of(Period.latest(Span.Week, it)) }

    val state: StateFlow<InsightsState?> = combine(counted, combine(trackers.mine, chosen, ::Pair), hidden.ids, review, plus.active) { d, (mine, id), never, review, has ->
        val t = mine.firstOrNull { it.id == id } ?: mine.firstOrNull { it.id == Trackers.FEELING } ?: mine.firstOrNull(); val chart = t?.let { Count.chart(d, it.id) }.orEmpty()
        InsightsState(d.today, Count.numbers(d), mine, t, t?.let { Count.faces(d, it.id) } ?: List(5) { 0 }, chart, Count.mostly(chart), d.of(Trackers.FEELING).size, if (has) Findings.look(d, never) else emptyList(), review, has)
    }.flowOn(dispatchers.work).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun choose(tracker: String) { chosen.value = tracker }
}

@Immutable data class FindingsState(val days: Int, val findings: List<Finding>)

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class FindingsViewModel(diary: WholeDiary, private val hidden: Hidden, clock: DiaryClock, dispatchers: DiaryDispatchers) : ViewModel() {
    val state: StateFlow<FindingsState?> = combine(diary.all, clock.days(), hidden.ids) { notes, today, never -> Diary(notes, today).let { FindingsState(it.of(Trackers.FEELING).size, Findings.look(it, never)) } }.flowOn(dispatchers.work).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun hide(finding: Finding) { viewModelScope.launch { hidden.hide(finding.id) } }
    fun show(finding: Finding) { viewModelScope.launch { hidden.show(finding.id) } }
}

/** [levels] is how many of the days had each face. */
@Immutable data class FindingDaysState(val today: LocalDate, val finding: Finding, val levels: List<Int>, val entries: List<EntryBrief>)

@AssistedInject
class FindingDaysViewModel(@Assisted private val key: FindingDaysKey, diary: WholeDiary, trackers: Trackers, photos: Photos, clock: DiaryClock, dispatchers: DiaryDispatchers) : ViewModel() {
    val state: StateFlow<FindingDaysState?> = combine(diary.all, clock.days(), trackers.all) { notes, today, who ->
        val d = Diary(notes, today); val f = Findings.look(d).firstOrNull { it.id == key.finding } ?: return@combine null; val feeling = d.of(Trackers.FEELING)
        // Of a tag only its own entries; of a kind of day everything that was written on it.
        val tag = when (f) { is Finding.Tag -> f.tag; is Finding.Person -> f.tag; is Finding.Theme -> f.tag; else -> null }; val entries = d.notes.filter { it.day in f.days && (tag == null || tag in it.tags) }.sortedWith(compareByDescending<com.nmp90.mysimplediary.notes.api.domain.Note> { it.day }.thenByDescending { it.time })
        FindingDaysState(today, f, (1..5).map { l -> f.days.count { day -> feeling[day]?.let(Trackers::level) == l } }, entries.map { n -> EntryBrief.of(n.id, n.day, n.time, n.text, n.track?.let { t -> who.firstOrNull { it.id == t.tracker }?.let { Shown(it.name, it.character, it.tint, t.level) } }, n.tags, n.background, n.font, photos::path) })
    }.flowOn(dispatchers.work).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: FindingDaysKey): FindingDaysViewModel }
}
