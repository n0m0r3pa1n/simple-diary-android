package com.nmp90.mysimplediary.dictation.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.dictation.api.ui.DictateKey
import com.nmp90.mysimplediary.dictation.impl.domain.DictationChoice
import com.nmp90.mysimplediary.dictation.impl.domain.Told
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.speech.Ear
import com.nmp90.mysimplediary.speech.Heard
import com.nmp90.mysimplediary.speech.Hearing
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate

enum class Step { Opening, Intro, Listening, Paused, Offline, NoMicrophone, Broken }

/** [text] is written down already; [maybe] is still being heard. [online] says that the voice goes to the service of the phone. */
data class DictateState(val day: LocalDate, val step: Step = Step.Opening, val text: String = "", val maybe: String = "", val loud: Float = 0f, val language: String = "en-US", val languages: List<String> = emptyList(), val online: Boolean = true, val quiet: Boolean = false)

/**
 * Listens as long as the person talks. Recognition stops by itself after each pause, so it is started again and again, until Done, until the app goes away,
 * or until nobody has said anything for a while: a microphone must not be left open by mistake.
 * [name] is kept with the screen, so that after a restart by the system the same entry goes on.
 */
@AssistedInject
class DictateViewModel(@Assisted private val key: DictateKey, @Assisted private val name: String, @Assisted private val own: String, private val ear: Ear, private val choice: DictationChoice, private val notes: NotesRepository, clock: DiaryClock, private val app: CoroutineScope) : ViewModel() {
    private val here = MutableStateFlow(DictateState(clock.today())); val state: StateFlow<DictateState> = here.asStateFlow()
    private var work: Job? = null; private var note: Long? = key.note; private val writing = Mutex(); private var began = ""

    init { viewModelScope.launch {
        val language = choice.language.first() ?: usual(own); note = note ?: notes.find(name); val before = note?.let { notes.note(it).first() }
        // Only what is told now is shown; the rest of the entry waits for it.
        began = if (key.note != null && before != null) Told.after(before.text) else ""; val told = if (key.note == null) before?.text.orEmpty() else ""
        here.update { it.copy(language = language, languages = (LANGUAGES + language).distinct(), online = ear.hears(language) != Hearing.OnPhone, text = told) }; here.update { it.copy(step = if (choice.agreed.first()) Step.Paused else Step.Intro) }
    } }

    /** The person has read what happens with the voice. */
    fun agree() { viewModelScope.launch { choice.agree() } }
    fun refused() = here.update { it.copy(step = Step.NoMicrophone) }
    fun speak(language: String) { val was = here.value.step; pause(); viewModelScope.launch { choice.speak(language); here.update { it.copy(language = language, online = ear.hears(language) != Hearing.OnPhone, step = if (was == Step.Intro) was else Step.Paused) }; if (was == Step.Listening) listen() } }

    fun listen() {
        if (work?.isActive == true) return; here.update { it.copy(step = Step.Listening, maybe = "", quiet = false) }
        work = viewModelScope.launch { var silent = 0
            while (true) {
                var said = false; var why = Heard.Why.Silence
                ear.listen(here.value.language).collect { h -> when (h) {
                    is Heard.Maybe -> { said = true; here.update { it.copy(maybe = Told.maybe(it.text, h.text)) } }
                    is Heard.Surely -> { said = true; here.update { it.copy(text = Told.add(it.text, h.text), maybe = "") }; write() }
                    is Heard.Loud -> here.update { it.copy(loud = h.level) }; is Heard.Ended -> why = h.why
                } }
                // Words that were heard but not confirmed are better than none.
                if (here.value.maybe.isNotEmpty()) { here.update { it.copy(text = Told.add(it.text, it.maybe), maybe = "") }; write() }
                if (why != Heard.Why.Silence) { here.update { it.copy(loud = 0f, step = when (why) { Heard.Why.NoConnection -> Step.Offline; Heard.Why.NotAllowed -> Step.NoMicrophone; else -> Step.Broken }) }; return@launch }
                silent = if (said) 0 else silent + 1; if (silent >= PATIENCE) { here.update { it.copy(loud = 0f, step = Step.Paused, quiet = true) }; return@launch }
            }
        }
    }
    fun pause() { work?.cancel(); work = null; val left = here.value.maybe; here.update { it.copy(step = if (it.step == Step.Listening) Step.Paused else it.step, loud = 0f, maybe = "", text = if (left.isEmpty()) it.text else Told.add(it.text, left)) }; if (left.isNotEmpty()) app.launch { write() } }

    private suspend fun write() = writing.withLock { val told = here.value.text; if (told.isNotBlank()) { val now = note?.let { notes.note(it).first() }
        note = notes.save(NoteDraft(id = note, day = now?.day, text = began + told, tags = now?.tags.orEmpty(), track = now?.track, uuid = name.takeIf { note == null })) ?: note } }
    /** Gives the entry to go on with, or null when nothing was said. */
    fun finish(then: (Long?) -> Unit) { pause(); viewModelScope.launch { write(); then(note.takeIf { here.value.text.isNotBlank() }) } }

    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: DictateKey, name: String, own: String): DictateViewModel }

    internal companion object { val LANGUAGES = listOf("bg-BG", "en-US"); const val PATIENCE = 4
        /** The language of the app, as recognition names it. */
        fun usual(own: String) = LANGUAGES.firstOrNull { it.substringBefore('-') == own.substringBefore('-') } ?: own }
}
