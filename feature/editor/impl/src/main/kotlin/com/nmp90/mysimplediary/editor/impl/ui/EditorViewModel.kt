package com.nmp90.mysimplediary.editor.impl.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.appearance.api.domain.Letters
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.editor.impl.domain.Asked
import com.nmp90.mysimplediary.editor.impl.domain.Questions
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.markdown.Tags
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.notes.api.domain.TrashRepository
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Everything around the words. The words themselves are in [EditorViewModel.text], because they change with every letter. */
@Immutable data class EditorState(
    val day: LocalDate,
    val today: LocalDate,
    val time: LocalTime? = null,
    /** Chosen and written in the text, as they are shown. Those [inText] go only when the text changes. */
    val tags: List<String> = emptyList(),
    val inText: Set<String> = emptySet(),
    /** All that the diary knows, the most used first. */
    val known: List<String> = emptyList(),
    val backdrop: Backdrop? = null,
    val font: EntryFont = EntryFont.Friendly,
    val size: Int = EntryFont.DEFAULT_SIZE,
    val pinned: Boolean = false,
    val blank: Boolean = true,
    /** What the face is about, and the face itself. Null when the person keeps track of nothing. */
    val tracker: Tracker? = null,
    val level: Int? = null,
    /** Which question to ask on an empty page, or null for none. */
    val question: Asked? = null,
    /** Templates of the person, for a page that is still empty. */
    val templates: List<String> = emptyList(),
    val plus: Boolean = false,
    /** The last words could not be written down. */
    val stuck: Boolean = false,
    val fresh: Boolean = false,
) {
    /** Neither a word nor a face. */
    val nothing: Boolean get() = blank && level == null
}

/**
 * Writes down what is typed while it is typed. There is no unsaved entry: at most the last [PAUSE] is only here, and leaving the app or the screen writes it at once.
 * [name] is kept with the screen, so that a new entry is found again when the system has closed the app.
 */
@AssistedInject
class EditorViewModel(
    @Assisted private val key: EditorKey, @Assisted private val name: String, private val notes: NotesRepository, private val trash: TrashRepository,
    private val letters: Letters, trackers: Trackers, private val questions: Questions, private val photos: Photos, private val plus: Plus, private val clock: DiaryClock, private val app: CoroutineScope,
) : ViewModel() {
    var text: String = ""; private set

    /** What the person decided here and is not only in the words. */
    private data class Mine(val ready: Boolean = false, val gone: Boolean = false, val id: Long? = null, val day: LocalDate? = null, val tags: List<String> = emptyList(), val inText: List<String> = emptyList(), val font: String? = null, val track: Track? = null, val blank: Boolean = true, val another: Int = 0, val stuck: Boolean = false)
    private val mine = MutableStateFlow(Mine())
    private var changed = false; private var left = false; private val writing = Mutex(); private val typed = Channel<Unit>(Channel.CONFLATED)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val note: Flow<Note?> = mine.map { it.id }.distinctUntilChanged().flatMapLatest { id -> if (id == null) flowOf(null) else notes.note(id) }
    private data class Usual(val size: Int, val ask: Boolean, val known: List<String>, val own: List<String>, val templates: List<String>, val plus: Boolean)
    private val usual = combine(letters.size, questions.on, notes.tags(), combine(questions.questions, questions.templates, ::Pair), plus.active) { size, ask, tags, (own, templates), has -> Usual(size, ask, tags.map { it.tag }, own, templates, has) }

    /** An entry keeps what it was marked with. A new one is asked about the feeling, or about the first thing the person follows instead. */
    private val about = combine(mine.map { it.track?.tracker }.distinctUntilChanged(), trackers.mine, trackers.all) { id, active, all -> if (id != null) all.firstOrNull { it.id == id } else active.firstOrNull { it.id == Trackers.FEELING } ?: active.firstOrNull() }

    val state: StateFlow<EditorState?> = combine(mine, note, clock.days(), usual, about) { m, n, today, (size, ask, known, own, templates, has), tracker ->
        if (!m.ready || (m.id != null && n == null)) return@combine null
        val day = m.day ?: n?.day ?: today; val inText = m.inText.map { t -> known.firstOrNull { it.equals(t, ignoreCase = true) } ?: t }
        EditorState(day, today, n?.time, (m.tags + inText).distinctBy(String::lowercase), inText.toSet(), known, Backdrop.of(n?.background), EntryFont.of(if (n == null) m.font else n.font), size.coerceIn(EntryFont.SIZES), n?.pinned == true, m.blank, tracker, m.track?.level,
            if (ask && m.blank && day == today) Asked(day, m.another, own) else null, templates, has, m.stuck, key.note == null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val followed = MutableSharedFlow<String>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    /** The whole text, when it was changed by another screen while the page is open. */
    val outside: Flow<String> = followed.onSubscription { emit(text) } // it may have changed while the page was being opened
    /** True when there is nothing to show, because the entry was deleted elsewhere. */
    val missing = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            val id = key.note ?: notes.find(name); val n = id?.let { notes.note(it).first() }
            if (key.note != null && n == null) { missing.value = true; return@launch }
            if (n != null) { text = n.text; val inText = Tags.inText(n.text); mine.value = Mine(true, id = n.id, tags = n.tags.filterNot { t -> inText.any { it.equals(t, ignoreCase = true) } }, inText = inText, font = n.font, track = n.track, blank = n.text.isBlank()) }
            else mine.value = Mine(true, day = key.day?.takeIf { it < clock.today() }, tags = listOfNotNull(key.tag), font = letters.forNewEntries.first())
            // An older version was brought back on another screen: the page follows, unless there are newer words here.
            launch { note.collect { if (it != null && !changed && it.text != text && !writing.isLocked) { text = it.text; followed.tryEmit(it.text); mine.update { m -> m.copy(blank = it.text.isBlank(), inText = Tags.inText(it.text)) } } } }
            for (t in typed) { delay(PAUSE); if (!write()) { delay(AGAIN); typed.trySend(Unit) } }
        }
    }

    fun type(words: String) { if (words == text) return; text = words; mine.update { it.copy(blank = words.isBlank()) }; touch() }
    private fun touch() { changed = true; typed.trySend(Unit) }

    /** The newest words, once the writing before it is over. False when the phone refuses, for example because it is full. */
    private suspend fun write(): Boolean = writing.withLock {
        val m = mine.value; if (!m.ready || m.gone || !changed) return@withLock true
        changed = false; val words = text; val inText = Tags.inText(words)
        try {
            val id = notes.save(NoteDraft(m.id, m.day, words, m.tags, m.track, name, m.font))
            mine.update { it.copy(id = id ?: it.id, inText = inText, stuck = false) }; true
        } catch (e: CancellationException) { changed = true; throw e } catch (_: Exception) { changed = true; mine.update { it.copy(stuck = true) }; false }
    }

    /** The app goes out of sight and may never come back. */
    fun flush() { app.launch { write() } }
    /** Leaves only when the words are safe. */
    fun finish(then: () -> Unit) { viewModelScope.launch { if (write() && !left) { left = true; then() } } }
    override fun onCleared() { app.launch { write(); mine.value.run { if (!gone && id != null) notes.leave(id) } } }

    fun moveTo(day: LocalDate) { if (day > clock.today()) return; mine.update { it.copy(day = day) }; touch() }
    fun toggle(tag: String) { mine.update { m -> m.copy(tags = if (m.tags.any { it.equals(tag, ignoreCase = true) }) m.tags.filterNot { it.equals(tag, ignoreCase = true) } else m.tags + tag) }; touch() }
    /** A tag or a person typed by hand. False when there is no name in it. */
    fun add(typed: String): Boolean { val tag = Tags.clean(typed) ?: return false; if (mine.value.run { tags + inText }.none { it.equals(tag, ignoreCase = true) }) toggle(state.value?.known?.firstOrNull { it.equals(tag, ignoreCase = true) } ?: tag); return true }
    /** The same face once more takes it back. */
    fun feel(level: Int) { val about = state.value?.tracker ?: return; mine.update { m -> m.copy(track = Track(about.id, level).takeIf { it != m.track }) }; touch() }
    fun anotherQuestion() = mine.update { it.copy(another = it.another + 1) }

    /** Photos chosen for this entry while another screen was in front. */
    val chosen: Flow<String> = photos.chosenFor(name)
    fun photo(id: String): String? = photos.path(id)
    /** One photo in an entry is free. Those that are there stay, whatever happens with Plus. */
    fun addPhoto(choose: (String) -> Unit, more: () -> Unit) { viewModelScope.launch { if (Markdown.photos(text) == 0 || plus.active.first()) choose(name) else more() } }

    /** The entry as something other screens can be opened for, made now if it was not there yet. */
    fun withEntry(then: (Long) -> Unit) { viewModelScope.launch { if (write()) { val m = mine.value; val id = m.id ?: notes.begin(NoteDraft(day = m.day, tags = m.tags, uuid = name, font = m.font)); mine.update { it.copy(id = id) }; then(id) } } }
    /** [then] gets false when three others are in sight already. */
    fun pin(then: (Boolean) -> Unit) = withEntry { id -> viewModelScope.launch { if (state.value?.pinned == true) notes.unpin(id) else then(notes.pin(id)) } }

    /** Deletes it with its last words, and gives [then] the way back. */
    fun delete(then: (undo: () -> Unit) -> Unit) = withEntry { id -> mine.update { it.copy(gone = true) }; app.launch { trash.delete(id) }; then { app.launch { trash.restore(id) } } }

    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: EditorKey, name: String): EditorViewModel }

    internal companion object { val PAUSE = 400.milliseconds; val AGAIN = 5.seconds }
}
