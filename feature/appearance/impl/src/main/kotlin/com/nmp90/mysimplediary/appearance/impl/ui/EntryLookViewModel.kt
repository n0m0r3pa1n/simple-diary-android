package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.appearance.api.domain.Letters
import com.nmp90.mysimplediary.appearance.impl.domain.FontShelf
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.richtext.Readable
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** The entry as it is, for trying things on. Both are empty when choosing for entries to come. */
data class Sample(val day: LocalDate? = null, val title: String? = null, val text: String = "")
data class EntryLook(val sample: Sample, val backdrop: Backdrop?, val font: EntryFont, val size: Int, val plus: Boolean, val fonts: List<EntryFont> = EntryFont.entries, val told: FontTold? = null) {
    fun locked(other: Backdrop?) = !plus && other != null && !other.free && other != backdrop
    fun locked(other: EntryFont) = !plus && !other.free && other != font
}

/** What came of a font that the person brought. */
enum class FontTold { NoCyrillic, Damaged, NoSpace }

/** For the backdrop and the font of an entry, or, without one, for the font of those to come. */
@AssistedInject
class EntryLookViewModel(@Assisted private val note: Long?, private val notes: NotesRepository, private val letters: Letters, private val photos: Photos, private val shelf: FontShelf, private val dispatchers: DiaryDispatchers, plus: Plus) : ViewModel() {
    private val own = MutableStateFlow(emptyList<EntryFont>() to null as FontTold?)
    private val brought = Channel<String>(Channel.UNLIMITED)
    /** The fonts that were just added, to be tried on at once. */
    val added: Flow<String> = brought.receiveAsFlow()
    init { refresh(null) }

    val state: StateFlow<EntryLook?> = combine(if (note == null) flowOf(null) else notes.note(note), letters.forNewEntries, letters.size, plus.active, own) { n, usual, size, has, (mine, told) ->
        val sample = if (n == null) Sample() else Sample(n.day, Markdown.title(n.text), Markdown.plain(Markdown.body(n.text)))
        EntryLook(sample, Backdrop.of(n?.background), EntryFont.of(if (note == null) usual else n?.font), size.coerceIn(EntryFont.SIZES), has, EntryFont.entries + mine, told)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun backdrop(backdrop: Backdrop?) { viewModelScope.launch { note?.let { notes.setBackground(it, backdrop?.id) } } }
    fun font(font: EntryFont, size: Int, forAll: Boolean) { viewModelScope.launch { if (note != null) notes.setFont(note, font.id); if (note == null || forAll) letters.useForNewEntries(font.id); letters.setSize(size) } }

    /** Photos chosen for [place] as something to write on, with the ink that can be read there. */
    fun ownPhotos(place: String): Flow<String> = photos.chosenFor(place).mapNotNull { id -> photos.path(id)?.let { withContext(dispatchers.work) { Readable.measure(id, it) }?.id } }

    fun addFont(address: String) { viewModelScope.launch { when (val f = shelf.add(address)) { is Outcome.Done -> { refresh(if (f.value.cyrillic) null else FontTold.NoCyrillic); brought.send(f.value.font.id) }; is Outcome.Failed -> refresh(if (f.reason == Outcome.Reason.NoSpace) FontTold.NoSpace else FontTold.Damaged) } } }
    /** The entries that were written with it go back to the usual letters. */
    fun removeFont(font: EntryFont) { viewModelScope.launch { shelf.remove(font); refresh(null) } }
    private fun refresh(told: FontTold?) { viewModelScope.launch { own.value = shelf.all() to told } }

    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(note: Long?): EntryLookViewModel }
}
