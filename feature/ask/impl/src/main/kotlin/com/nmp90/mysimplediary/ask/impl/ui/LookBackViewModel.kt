package com.nmp90.mysimplediary.ask.impl.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.insights.api.domain.Reviews
import com.nmp90.mysimplediary.insights.api.domain.Span
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.NotesSearch
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** [known] are all tags and people there are, the most used first. */
@Immutable data class LookBackState(val today: LocalDate, val period: Period, val tags: Set<String> = emptySet(), val known: List<String> = emptyList(), val review: Review? = null, val entries: List<EntryBrief> = emptyList()) { val last: Boolean get() = period.to >= today }

@OptIn(ExperimentalCoroutinesApi::class)
@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class LookBackViewModel(private val reviews: Reviews, private val notes: NotesRepository, private val search: NotesSearch, private val trackers: Trackers, private val photos: Photos, clock: DiaryClock) : ViewModel() {
    private val today = clock.today()
    private val choice = MutableStateFlow(Period.latest(Span.Week, today) to emptySet<String>())

    val state: StateFlow<LookBackState?> = choice.flatMapLatest { (period, tags) ->
        // The entries of the period come from the database by date and by tag, so nothing else is ever read for this screen.
        combine(reviews.of(period, tags), search.search(SearchQuery(tags = tags, from = period.from, to = minOf(period.to, today))), trackers.all, notes.tags().map { l -> l.map { it.tag } }) { review, found, who, known ->
            LookBackState(today, period, tags, known, review, found.map { it.note }.map { n -> EntryBrief.of(n.id, n.day, n.time, n.text, n.track?.let { t -> who.firstOrNull { it.id == t.tracker }?.let { Shown(it.name, it.character, it.tint, t.level) } }, n.tags, n.background, n.font, photos::path) })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun span(span: Span) = choice.update { (_, tags) -> Period.latest(span, today) to tags }
    /** Never into days that have not come. */
    fun move(by: Int) = choice.update { (p, tags) -> p.move(by).let { if (it.from > today) p else it } to tags }
    fun toggle(tag: String) = choice.update { (p, tags) -> p to (if (tag in tags) tags - tag else tags + tag) }
    fun wholeDiary() = choice.update { (p, _) -> p to emptySet() }
    /** Keeps the review as an entry of today and opens it, because the person may want to add something. */
    fun keep(text: String, open: (Long) -> Unit) { viewModelScope.launch { notes.save(NoteDraft(text = text))?.let(open) } }
}
