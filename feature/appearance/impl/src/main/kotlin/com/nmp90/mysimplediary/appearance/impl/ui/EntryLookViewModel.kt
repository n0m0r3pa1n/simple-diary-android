package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.appearance.api.domain.Letters
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** The entry as it is, for trying things on. Both are empty when choosing for entries to come. */
data class Sample(val day: LocalDate? = null, val title: String? = null, val text: String = "")
data class EntryLook(val sample: Sample, val backdrop: Backdrop?, val font: EntryFont, val size: Int, val plus: Boolean) {
    fun locked(other: Backdrop?) = !plus && other != null && !other.free && other != backdrop
    fun locked(other: EntryFont) = !plus && !other.free && other != font
}

/** For the backdrop and the font of an entry, or, without one, for the font of those to come. */
@AssistedInject
class EntryLookViewModel(@Assisted private val note: Long?, private val notes: NotesRepository, private val letters: Letters, plus: Plus) : ViewModel() {
    val state: StateFlow<EntryLook?> = combine(if (note == null) flowOf(null) else notes.note(note), letters.forNewEntries, letters.size, plus.active) { n, usual, size, has ->
        val sample = if (n == null) Sample() else Sample(n.day, Markdown.title(n.text), Markdown.plain(Markdown.body(n.text)))
        EntryLook(sample, Backdrop.of(n?.background), EntryFont.of(if (note == null) usual else n?.font), size.coerceIn(EntryFont.SIZES), has)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun backdrop(backdrop: Backdrop?) { viewModelScope.launch { note?.let { notes.setBackground(it, backdrop?.id) } } }
    fun font(font: EntryFont, size: Int, forAll: Boolean) { viewModelScope.launch { if (note != null) notes.setFont(note, font.id); if (note == null || forAll) letters.useForNewEntries(font.id); letters.setSize(size) } }

    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(note: Long?): EntryLookViewModel }
}
