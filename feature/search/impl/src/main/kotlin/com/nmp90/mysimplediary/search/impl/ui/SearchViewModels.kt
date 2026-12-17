package com.nmp90.mysimplediary.search.impl.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import com.nmp90.mysimplediary.ai.api.domain.Meaning
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.NotesSearch
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.search.api.ui.TagKey
import com.nmp90.mysimplediary.search.impl.domain.Recent
import com.nmp90.mysimplediary.search.impl.domain.Since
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** What the person is looking for. Every part narrows it further. */
@Immutable data class Wanted(val words: String = "", val since: Since = Since.Any, val level: Int? = null, val tags: Set<String> = emptySet(), val photos: Boolean = false) { val nothing get() = words.isBlank() && since == Since.Any && level == null && tags.isEmpty() && !photos }

@Immutable data class Hit(val id: Long, val day: LocalDate, val title: String?, val titleMarks: List<IntRange>, val snippet: String, val marks: List<IntRange>, val shown: Shown?)
/** [hits] is null while nothing is looked for, and [asked] is the thing the faces are about. [near] do not say the words but mean the same; they are there only where AI on the phone is on. */
@Immutable data class SearchState(val wanted: Wanted, val recent: List<String> = emptyList(), val tags: List<String> = emptyList(), val asked: Tracker? = null, val hits: List<Hit>? = null, val near: List<Hit> = emptyList())

private fun shown(note: Note, who: List<Tracker>) = note.track?.let { t -> who.firstOrNull { it.id == t.tracker }?.let { Shown(it.name, it.character, it.tint, t.level) } }

@OptIn(ExperimentalCoroutinesApi::class)
@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class SearchViewModel(private val search: NotesSearch, private val notes: NotesRepository, trackers: Trackers, private val meaning: Meaning, private val recent: Recent, private val clock: DiaryClock) : ViewModel() {
    private val wanted = MutableStateFlow(Wanted())
    private val asked = trackers.mine.map { m -> m.firstOrNull { it.id == Trackers.FEELING } ?: m.firstOrNull() }.distinctUntilChanged()

    private val hits: Flow<List<Hit>?> = combine(wanted, asked, trackers.all) { w, a, who -> Triple(w, a, who) }.distinctUntilChanged().flatMapLatest { (w, a, who) -> flow {
        if (w.nothing) return@flow emit(null)
        // A moment, so that each letter of a word does not search the whole diary.
        if (w.words.isNotBlank()) delay(120)
        emitAll(search.search(query(w, a)).map { found -> found.map { Hit(it.note.id, it.note.day, it.title, it.titleMarks, it.snippet, it.marks, shown(it.note, who)) } })
    } }
    /** The words for which they were found are kept beside them, so that those for the letter before are never shown. */
    private val near: Flow<Pair<Wanted, List<Hit>>> = combine(wanted, asked, trackers.all, meaning.ready, meaning.caughtUp, ::Asked).distinctUntilChanged().transformLatest { (w, a, who, on) ->
        if (!on || w != shownFor) emit(w to emptyList()); shownFor = w; if (!on || w.words.trim().length < 3) return@transformLatest
        // The model is asked when the typing stops, and looks only where the filters allow.
        delay(450); val filters = query(w, a).copy(words = ""); val among = if (filters.isEmpty) null else search.search(filters).first().map { it.note.id }.toSet()
        emit(w to meaning.near(w.words, among, NEAR).mapNotNull { notes.note(it.note).first() }.map { n -> Hit(n.id, n.day, Markdown.title(n.text), emptyList(), Markdown.plain(Markdown.body(n.text)).replace('\n', ' ').let { t -> if (t.length > 160) t.take(160).substringBeforeLast(' ') + "…" else t }, emptyList(), shown(n, who)) })
    }
    private data class Asked(val wanted: Wanted, val about: Tracker?, val who: List<Tracker>, val on: Boolean, val round: Int)
    private var shownFor: Wanted? = null
    private fun query(w: Wanted, a: Tracker?) = SearchQuery(w.words, w.tags, if (w.level != null) a?.id else null, setOfNotNull(w.level), w.photos, w.since.from(clock.today()))

    val state: StateFlow<SearchState> = combine(wanted, recent.words, notes.tags().map { l -> l.map { it.tag } }, asked, combine(hits, near, ::Pair)) { w, r, t, a, (h, n) -> SearchState(w, r, t, a, if (w.nothing) null else h, if (w.nothing || h == null || n.first != w) emptyList() else n.second.filter { x -> h.none { it.id == x.id } }) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchState(Wanted()))

    fun change(how: (Wanted) -> Wanted) = wanted.update(how)
    /** Words are remembered once they led somewhere, not while they are typed. */
    fun remember() { val w = wanted.value.words; viewModelScope.launch { recent.add(w) } }
    fun forget() { viewModelScope.launch { recent.forget() } }
    private companion object { const val NEAR = 5 }
}

sealed interface TagItem { data class Day(val day: LocalDate) : TagItem; data class Entry(val entry: EntryBrief) : TagItem }
@Immutable data class TagState(val tag: String, val today: LocalDate, val all: Int = 0, val thisMonth: Int = 0)

@AssistedInject
class TagViewModel(@Assisted private val key: TagKey, notes: NotesRepository, trackers: Trackers, private val photos: Photos, clock: DiaryClock) : ViewModel() {
    val state: StateFlow<TagState?> = combine(clock.days(), notes.sizeOf(key.tag)) { today, size -> TagState(key.tag, today, size.all, size.thisMonth) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val entries: Flow<PagingData<TagItem>> = combine(notes.withTag(key.tag).cachedIn(viewModelScope), trackers.all, ::byDay).cachedIn(viewModelScope)
    internal fun byDay(page: PagingData<Note>, who: List<Tracker>): PagingData<TagItem> =
        page.map { n -> TagItem.Entry(EntryBrief.of(n.id, n.day, n.time, n.text, shown(n, who), n.tags - key.tag, n.background, n.font, photos::path)) }.insertSeparators { a, b -> if (b != null && a?.entry?.day != b.entry.day) TagItem.Day(b.entry.day) else null }
    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: TagKey): TagViewModel }
}
