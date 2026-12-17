package com.nmp90.mysimplediary.calendar.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.calendar.impl.R
import com.nmp90.mysimplediary.notes.api.domain.Memories
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.EntryCard
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.monthText
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate

/** [entries] are the newest first. [empty] are the years since [first] that have nothing on this day. */
@Immutable data class OnThisDayState(val today: LocalDate, val entries: List<EntryBrief> = emptyList(), val empty: List<Int> = emptyList(), val first: LocalDate? = null)

@OptIn(ExperimentalCoroutinesApi::class)
@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class OnThisDayViewModel(memories: Memories, trackers: Trackers, photos: Photos, clock: DiaryClock) : ViewModel() {
    val state: StateFlow<OnThisDayState?> = clock.days().flatMapLatest { today -> combine(memories.of(today), memories.first, trackers.all) { notes, first, who ->
        val there = notes.mapTo(HashSet()) { it.day.year }
        OnThisDayState(today, notes.map { it.brief(who, photos) }, first?.let { f -> (today.year - 1 downTo f.year).filter { y -> y !in there && (y > f.year || "$f".substring(5) <= "$today".substring(5)) } }.orEmpty(), first)
    } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable internal fun OnThisDayRoute(onBack: () -> Unit, onOpen: (Long) -> Unit, onTag: (String) -> Unit, model: OnThisDayViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { OnThisDayScreen(it, onBack, onOpen, onTag) }
}

@Composable internal fun OnThisDayScreen(state: OnThisDayState, onBack: () -> Unit, onOpen: (Long) -> Unit, onTag: (String) -> Unit) = Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
    if (LocalDensity.current.fontScale <= 1.3f && state.entries.size < 4) Corner(Scene.Memories, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(stringResource(R.string.memories_title), style = MaterialTheme.typography.titleLarge) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(), Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.memories_years, Words.Day(state.today).text()), Modifier.padding(start = 4.dp, top = 4.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            if (state.entries.isEmpty()) Text(stringResource(R.string.memories_nothing), Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyLarge)
            for ((year, entries) in state.entries.groupBy { it.day.year }) {
                val ago = state.today.year - year; Text(if (ago == 1) stringResource(R.string.memories_last, "$year") else pluralStringResource(R.plurals.memories_ago, ago, ago, "$year"), Modifier.padding(start = 4.dp, top = 6.dp).semantics { heading() }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                for (e in entries) EntryCard(e, { onOpen(e.id) }, onTag)
            }
            val said = listOfNotNull(if (state.empty.isEmpty() || state.entries.isEmpty()) null else stringResource(R.string.memories_none, state.empty.joinToString(", ")), state.first?.let { stringResource(R.string.memories_first, monthText(it)) })
            if (said.isNotEmpty()) Text(said.joinToString(" "), Modifier.padding(horizontal = 4.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Box(Modifier.size(150.dp))
        }
    }
}
