package com.nmp90.mysimplediary.ask.impl.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.ai.api.domain.Meaning
import com.nmp90.mysimplediary.ai.api.domain.Teller
import com.nmp90.mysimplediary.ask.api.ui.AskKey
import com.nmp90.mysimplediary.ask.impl.domain.Asking
import com.nmp90.mysimplediary.ask.impl.domain.Brief
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime

/** How an answer is known: the last time of a feeling, the days that were asked about, or entries that are about it. */
enum class Kind { LastTime, Days, About }
enum class Step { Looking, Writing, Done, Interrupted }

/** [said] is written by the model, and is null when nobody wrote anything. Without [entries] there is no answer. */
@Immutable data class Answer(val question: String, val step: Step = Step.Looking, val kind: Kind = Kind.About, val entries: List<EntryBrief> = emptyList(), val review: Review? = null, val said: String? = null)
/** [hour] chooses the greeting. [known] are all tags and people, the most used first, and [offer] is true where finding by meaning is not on. */
@Immutable data class AskState(val today: LocalDate, val hour: Int, val tags: Set<String> = emptySet(), val known: List<String> = emptyList(), val answer: Answer? = null, val offer: Boolean = false)

@AssistedInject
class AskViewModel(@Assisted private val key: AskKey, private val asking: Asking, private val teller: Teller, meaning: Meaning, private val notes: NotesRepository, private val trackers: Trackers, private val photos: Photos, private val clock: DiaryClock) : ViewModel() {
    private val _state = MutableStateFlow(AskState(clock.today(), clock.now().toLocalDateTime(clock.zone()).hour)); val state: StateFlow<AskState> = _state.asStateFlow()
    private var work: Job? = null

    init {
        combine(notes.tags(), meaning.ready) { t, m -> _state.update { it.copy(known = t.map { u -> u.tag }, offer = !m) } }.launchIn(viewModelScope)
        key.question?.let(::ask)
    }

    /** A new question stops the answer to the one before. Questions and answers are kept nowhere, unless the person keeps one. */
    fun ask(question: String) {
        val text = question.trim(); if (text.isEmpty()) return; work?.cancel(); change(Answer(text))
        work = viewModelScope.launch {
            val only = _state.value.tags; val ground = asking.ground(text, _state.value.today, only); val who = trackers.all.first()
            val entries = ground.entries.map { n -> EntryBrief.of(n.id, n.day, n.time, n.text, n.track?.let { t -> who.firstOrNull { it.id == t.tracker }?.let { Shown(it.name, it.character, it.tint, t.level) } }, n.tags, n.background, n.font, photos::path) }
            val answer = Answer(text, Step.Done, if (ground.question.felt.isNotEmpty()) Kind.LastTime else if (ground.question.about.isEmpty() && ground.question.days != null) Kind.Days else Kind.About, entries, ground.review); change(answer)
            // Without entries the model is not asked, because it would make something up. The last time of a feeling is known from the numbers alone.
            if (entries.isEmpty() || answer.kind == Kind.LastTime || !teller.ready.first()) return@launch
            change(answer.copy(step = Step.Writing)); var whole = false
            teller.tell(Brief.RULES, Brief.facts(ground.entries, ground.review?.let(Brief::numbers), text)).collect { whole = it.whole; change(answer.copy(step = if (it.whole) Step.Done else Step.Writing, said = it.text)) }
            if (!whole) _state.value.answer?.let { change(it.copy(step = Step.Interrupted)) }
        }
    }
    private fun change(answer: Answer?) = _state.update { it.copy(answer = answer) }
    fun again() { _state.value.answer?.let { ask(it.question) } }
    /** Back to the questions. */
    fun leave() { work?.cancel(); change(null) }

    fun toggle(tag: String) { _state.update { it.copy(tags = if (tag in it.tags) it.tags - tag else it.tags + tag) }; again() }
    fun wholeDiary() { _state.update { it.copy(tags = emptySet()) }; again() }
    fun keep(text: String, open: (Long) -> Unit) { viewModelScope.launch { notes.save(NoteDraft(text = text))?.let(open) } }

    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: AskKey): AskViewModel }
}
