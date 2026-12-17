package com.nmp90.mysimplediary.editor.impl.ui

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.editor.api.ui.VersionsKey
import com.nmp90.mysimplediary.editor.impl.R
import com.nmp90.mysimplediary.editor.impl.domain.Difference
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.VersionsRepository
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.ChoiceDot
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.pastDayText
import com.nmp90.mysimplediary.ui.timeText
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime

/** [more] is how many words it has beyond the entry of today, less than zero when it is shorter. */
@Immutable data class Version(val id: Long, val written: LocalDateTime, val text: String, val more: Int)
@Immutable data class VersionsState(val today: LocalDate, val now: String, val changed: LocalDateTime, val versions: List<Version>)

@AssistedInject
class VersionsViewModel(@Assisted private val key: VersionsKey, notes: NotesRepository, private val versions: VersionsRepository, clock: DiaryClock) : ViewModel() {
    val state: StateFlow<VersionsState?> = combine(notes.note(key.note), versions.versions(key.note)) { n, all ->
        if (n == null) null else { val now = Difference.words(Markdown.plain(n.text)); VersionsState(clock.today(), n.text, n.changed.toLocalDateTime(clock.zone()), all.map { Version(it.id, it.written.toLocalDateTime(clock.zone()), it.text, Difference.words(Markdown.plain(it.text)) - now) }) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun restore(version: Long, then: () -> Unit) { viewModelScope.launch { versions.restore(key.note, version); then() } }
    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: VersionsKey): VersionsViewModel }
}

@Composable internal fun VersionsRoute(key: VersionsKey, onBack: () -> Unit, model: VersionsViewModel = assistedMetroViewModel<VersionsViewModel, VersionsViewModel.Factory> { create(key) }) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { VersionsScreen(it, onBack) { id -> model.restore(id, onBack) } }
}

/** One version is read at a time, with what is missing from today's entry marked in it. */
@Composable internal fun VersionsScreen(state: VersionsState, onBack: () -> Unit, onRestore: (Long) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(state.versions.firstOrNull()?.id) }; val version = state.versions.firstOrNull { it.id == chosen }
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        if (LocalDensity.current.fontScale <= 1.3f) Corner(Scene.Versions, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(stringResource(R.string.versions_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, top = 10.dp, end = 16.dp), Arrangement.spacedBy(14.dp)) {
                if (state.versions.isEmpty()) Text(stringResource(R.string.versions_none), Modifier.padding(4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                else {
                    val text = version?.text ?: state.now; val plain = remember(text) { Markdown.plain(text) }; val marks = remember(text, state.now) { if (version == null) emptyList() else Difference.missing(plain, Markdown.plain(state.now)) }
                    val style = SpanStyle(background = MaterialTheme.colorScheme.primaryContainer, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    DiaryCard { Text(remember(plain, marks, style) { AnnotatedString(plain, marks.map { AnnotatedString.Range(style, it.first, it.last + 1) }) }, Modifier.heightIn(min = 120.dp).padding(vertical = 14.dp), style = EntryFont.Friendly.text(16)) }
                    DiaryCard { Column(Modifier.selectableGroup()) {
                        Line(state.changed, version == null, state.today, stringResource(R.string.versions_current)) { chosen = null }
                        for (v in state.versions) { HorizontalDivider(color = Diary.colors.hairline); Line(v.written, v.id == chosen, state.today, if (v.more > 0) pluralStringResource(R.plurals.versions_more, v.more, v.more) else if (v.more < 0) stringResource(R.string.versions_shorter) else stringResource(R.string.versions_other)) { chosen = v.id } }
                    } }
                }
                Box(Modifier.size(8.dp))
            }
            if (version != null) { Text(stringResource(R.string.versions_about), Modifier.fillMaxWidth().padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center); MainButton(stringResource(R.string.versions_restore), { onRestore(version.id) }, Modifier.padding(16.dp).navigationBarsPadding()) }
        }
    }
}

@Composable private fun Line(at: LocalDateTime, on: Boolean, today: LocalDate, said: String, onPick: () -> Unit) = Row(Modifier.fillMaxWidth().selectable(on, role = Role.RadioButton, onClick = onPick).heightIn(min = 52.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    val whenText = "${pastDayText(at.date, today)}, ${timeText(at.time)}"; ChoiceDot(on)
    // With large letters the two do not fit beside each other.
    if (LocalDensity.current.fontScale > 1.3f) Column(Modifier.weight(1f)) { Text(whenText, style = MaterialTheme.typography.titleSmall); Text(said, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
    else { Text(whenText, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall); Text(said, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End) }
}
