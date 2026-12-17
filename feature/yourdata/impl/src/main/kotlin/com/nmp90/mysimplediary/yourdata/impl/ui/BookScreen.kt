package com.nmp90.mysimplediary.yourdata.impl.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.appearance.api.domain.House
import com.nmp90.mysimplediary.art.HouseAt
import com.nmp90.mysimplediary.art.HouseView
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.WholeDiary
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.ChoiceDot
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.SheetOver
import com.nmp90.mysimplediary.ui.SheetPage
import com.nmp90.mysimplediary.ui.monthText
import com.nmp90.mysimplediary.yourdata.impl.R
import com.nmp90.mysimplediary.yourdata.impl.domain.BookPlan
import com.nmp90.mysimplediary.yourdata.impl.domain.Bookbinder
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Days that make a book: a [year], one [month] of it, or everything when both are empty. */
data class Which(val year: Int? = null, val month: LocalDate? = null, val photos: Int = 0)

/** [pages] is empty while they are counted. */
@Immutable data class BookState(val choices: List<Which> = emptyList(), val chosen: Which = Which(), val photos: Boolean = true, val tracked: Boolean = true, val pages: Int? = null, val place: String = "hills", val export: ExportState = ExportState.Waiting)

@OptIn(ExperimentalCoroutinesApi::class)
@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class BookViewModel(diary: WholeDiary, private val binder: Bookbinder, house: House, private val clock: DiaryClock, dispatchers: DiaryDispatchers) : ViewModel() {
    private data class Choice(val which: Which? = null, val photos: Boolean = true, val tracked: Boolean = true)
    private val choice = MutableStateFlow(Choice()); private val export = MutableStateFlow<ExportState>(ExportState.Waiting); private var work: Job? = null; private var first = clock.today(); private var last = clock.today()

    private val choices = diary.all.map { all ->
        first = all.firstOrNull()?.day ?: clock.today(); last = all.lastOrNull()?.day ?: clock.today(); fun count(l: List<com.nmp90.mysimplediary.notes.api.domain.Note>) = l.sumOf { Markdown.photos(it.text) }
        val years = all.groupBy { it.day.year }.toSortedMap(reverseOrder()); val months = all.groupBy { LocalDate(it.day.year, it.day.month, 1) }.toSortedMap(reverseOrder())
        years.map { (y, l) -> Which(y, photos = count(l)) } + (if (years.size > 1) listOf(Which(photos = count(all))) else emptyList()) + months.entries.take(12).map { (m, l) -> Which(month = m, photos = count(l)) }
    }.distinctUntilChanged().flowOn(dispatchers.work)
    private val asked = combine(choices, choice) { all, c -> Triple(all, c, all.firstOrNull { it.year == c.which?.year && it.month == c.which?.month && c.which != null } ?: all.firstOrNull() ?: Which()) }.distinctUntilChanged()
    private val pages = asked.transformLatest { (all, c, w) -> emit(null); if (all.isNotEmpty()) emit(binder.pages(plan(w, c.photos, c.tracked, ""))) }

    val state: StateFlow<BookState?> = combine(asked, pages, house.place, export) { (all, c, w), n, place, e -> BookState(all, w, c.photos, c.tracked, n, place, e) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun plan(w: Which, photos: Boolean, tracked: Boolean, title: String): BookPlan { val (from, to) = w.month?.let { it to it.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY) } ?: w.year?.let { LocalDate(it, 1, 1) to LocalDate(it, 12, 31) } ?: (first to last); return BookPlan(from, to, title, photos, tracked) }
    fun choose(which: Which) { choice.update { it.copy(which = which) }; again() }
    fun photos(on: Boolean) { choice.update { it.copy(photos = on) }; again() }
    fun tracked(on: Boolean) { choice.update { it.copy(tracked = on) }; again() }
    private fun again() { if (export.value !is ExportState.Writing) export.value = ExportState.Waiting }
    fun save(address: String, title: String) {
        val s = state.value ?: return; if (export.value is ExportState.Writing) return; export.value = ExportState.Writing(0f)
        work = viewModelScope.launch { export.value = when (val r = binder.bind(plan(s.chosen, s.photos, s.tracked, title), address) { export.value = ExportState.Writing(it) }) { is Outcome.Done -> ExportState.Done; is Outcome.Failed -> ExportState.Failed(r.reason) } }
    }
    fun stop() { work?.cancel(); export.value = ExportState.Waiting }
}

internal class BookWays(val onBack: () -> Unit = {}, val onChoose: (Which) -> Unit = {}, val onPhotos: (Boolean) -> Unit = {}, val onTracked: (Boolean) -> Unit = {}, val onSave: () -> Unit = {}, val onStop: () -> Unit = {})

@Composable internal fun BookRoute(onBack: () -> Unit, model: BookViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle(); val title = state?.chosen?.title().orEmpty()
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { if (it != null) model.save(it.toString(), title) }
    state?.let { BookScreen(it, BookWays(onBack, model::choose, model::photos, model::tracked, { choose.launch("my-diary-${it.chosen.month?.toString()?.take(7) ?: it.chosen.year ?: "all"}.pdf") }, model::stop)) }
}

@Composable private fun Which.title(): String = month?.let { monthText(it) } ?: year?.toString() ?: stringResource(R.string.book_everything)

@Composable internal fun BookScreen(state: BookState, ways: BookWays) {
    var choosing by rememberSaveable { mutableStateOf(false) }; val e = state.export; val busy = e is ExportState.Writing
    Column(Modifier.fillMaxSize().background(Diary.colors.room).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(ways.onBack); Text(stringResource(R.string.book_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
            Cover(state, Modifier.align(Alignment.CenterHorizontally))
            Column(Modifier.padding(horizontal = 4.dp), Arrangement.spacedBy(4.dp)) { Text(if (state.pages == null) stringResource(R.string.book_counting) else pluralStringResource(R.plurals.book_pages, state.pages, state.pages), Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineSmall); Text(stringResource(R.string.book_about), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
            DiaryCard {
                DiaryRow(stringResource(R.string.book_days), detail = state.chosen.title(), icon = DiaryIcons.Calendar, onClick = { if (!busy) choosing = true })
                DiaryRow(stringResource(R.string.book_photos), detail = pluralStringResource(R.plurals.book_photos_count, state.chosen.photos, state.chosen.photos), icon = DiaryIcons.Picture, divided = true, checked = state.photos, onChecked = { if (!busy) ways.onPhotos(it) })
                DiaryRow(stringResource(R.string.book_tracked), detail = stringResource(R.string.book_tracked_detail), icon = DiaryIcons.Smile, divided = true, checked = state.tracked, onChecked = { if (!busy) ways.onTracked(it) })
            }
            val said = when (e) { ExportState.Done -> R.string.book_done; is ExportState.Failed -> if (e.reason == Outcome.Reason.NoSpace) R.string.export_no_space else R.string.export_not_allowed; is ExportState.Writing -> R.string.book_making; ExportState.Waiting -> null }
            if (said != null) Text(stringResource(said), Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = if (e is ExportState.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
            Box(Modifier.size(8.dp))
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp).navigationBarsPadding(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            if (e is ExportState.Writing) { LinearProgressIndicator({ e.progress }, Modifier.fillMaxWidth()); TextButton(ways.onStop, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.book_stop)) } } else MainButton(stringResource(R.string.book_save), ways.onSave, enabled = state.pages != null)
        }
    }
    if (choosing) SheetOver({ choosing = false }) { BookDaysSheet(state) { choosing = false; ways.onChoose(it) } }
}

/** The book as it will look from outside. Its letters are a picture and do not grow. */
@Composable private fun Cover(state: BookState, modifier: Modifier) = Surface(modifier.width(150.dp).aspectRatio(.74f).clearAndSetSemantics {}, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp), Diary.colors.moods[4], com.nmp90.mysimplediary.ui.OnMood.second, shadowElevation = 6.dp) {
    Column { androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(androidx.compose.ui.platform.LocalDensity.current.density, 1f)) { Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp)) { Text(state.chosen.title(), style = MaterialTheme.typography.titleLarge, maxLines = 2); Text(stringResource(R.string.book_my_diary), style = MaterialTheme.typography.labelSmall) } }
        Box(Modifier.weight(1f)); HouseAt(Place.entries.firstOrNull { it.id == state.place } ?: Place.Hills, Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(bottomEnd = 12.dp)), Diary.look.copy(dark = false), HouseView.Close) }
}

@Composable internal fun BookDaysSheet(state: BookState, onChoose: (Which) -> Unit) = SheetPage(stringResource(R.string.book_days)) {
    Column(Modifier.selectableGroup().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) { for (w in state.choices) Row(Modifier.fillMaxWidth().selectable(w == state.chosen, role = Role.RadioButton) { onChoose(w) }.heightIn(min = 52.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { ChoiceDot(w == state.chosen); Text(w.title(), style = MaterialTheme.typography.titleSmall) } }
}
