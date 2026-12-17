package com.nmp90.mysimplediary.insights.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.insights.api.ui.FindingDaysKey
import com.nmp90.mysimplediary.insights.impl.R
import com.nmp90.mysimplediary.insights.impl.domain.Finding
import com.nmp90.mysimplediary.navigation.Notice
import com.nmp90.mysimplediary.navigation.Notices
import com.nmp90.mysimplediary.richtext.EntryLines
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.firstWeekday
import com.nmp90.mysimplediary.ui.pastDayText
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable private fun Top(title: String, onBack: () -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }

@Composable internal fun FindingsRoute(notices: Notices, onBack: () -> Unit, onDays: (String) -> Unit, model: FindingsViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { FindingsScreen(it, onBack, onDays) { f -> model.hide(f); notices.show(Notice(Words.Res(R.string.findings_hidden), Words.Res(R.string.findings_undo)) { model.show(f) }) } }
}

@Composable internal fun FindingsScreen(state: FindingsState, onBack: () -> Unit, onDays: (String) -> Unit, onHide: (Finding) -> Unit) = Column(Modifier.fillMaxSize().background(Diary.colors.room).statusBarsPadding()) {
    Top(stringResource(R.string.findings_title), onBack)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(), Arrangement.spacedBy(12.dp)) {
        Text(pluralStringResource(R.plurals.findings_from, state.days, state.days), Modifier.padding(horizontal = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        if (state.findings.isEmpty()) Text(stringResource(R.string.findings_none), Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyLarge)
        for (f in state.findings) DiaryCard { Column(Modifier.padding(top = 12.dp, bottom = 4.dp), Arrangement.spacedBy(10.dp)) {
            val title = f.title(); Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            if (f is Finding.Weekday) WeekChart(f.week, f.hardest, firstWeekday()) else Bars(f.bars())
            FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
                Text(f.from(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                // Both say what they are about, for someone who jumps from button to button.
                Row { val hide = stringResource(R.string.findings_hide); val see = stringResource(R.string.findings_days); TextButton({ onHide(f) }, Modifier.heightIn(min = 48.dp).semantics { contentDescription = "$hide: $title" }) { Text(hide, color = MaterialTheme.colorScheme.onSurfaceVariant) }; TextButton({ onDays(f.id) }, Modifier.heightIn(min = 48.dp).semantics { contentDescription = "$see: $title" }) { Text(see) } }
            }
        } }
        Box(Modifier.size(8.dp))
    }
}

@Composable internal fun FindingDaysRoute(key: FindingDaysKey, onBack: () -> Unit, onOpen: (Long) -> Unit, model: FindingDaysViewModel = assistedMetroViewModel<FindingDaysViewModel, FindingDaysViewModel.Factory> { create(key) }) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { FindingDaysScreen(it, onBack, onOpen) }
}

@Composable internal fun FindingDaysScreen(state: FindingDaysState, onBack: () -> Unit, onOpen: (Long) -> Unit) = Column(Modifier.fillMaxSize().background(Diary.colors.room).statusBarsPadding()) {
    var all by rememberSaveable { mutableStateOf(false) }; val shown = if (all) state.entries else state.entries.take(FEW); val marked = state.levels.sum()
    Top(state.finding.title(), onBack)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
        DiaryCard { Column(Modifier.padding(vertical = 14.dp), Arrangement.spacedBy(10.dp)) {
            if (marked > 0) { val top = state.levels.indexOf(state.levels.max()) + 1; Text(stringResource(R.string.days_most, state.levels.max(), marked, levelText(top).lowercase()), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium); Shares(state.levels)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) { for (l in 5 downTo 1) if (state.levels[l - 1] > 0) Row(Modifier.semanticsTogether(), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(Diary.colors.moods[l - 1], CircleShape)); Text("${levelText(l)} ${state.levels[l - 1]}", style = MaterialTheme.typography.bodySmall) } } }
            Text(stringResource(R.string.days_no_cause), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        } }
        for ((day, entries) in shown.groupBy { it.day }) { Text(pastDayText(day, state.today), Modifier.padding(start = 4.dp, top = 4.dp).semantics { heading() }, style = MaterialTheme.typography.titleSmall); EntryLines(entries, onOpen, null) }
        Box(Modifier.size(8.dp))
    }
    if (state.entries.size > FEW && !all) MainButton(pluralStringResource(R.plurals.days_all, state.entries.size, state.entries.size), { all = true }, Modifier.padding(16.dp).navigationBarsPadding())
}
private const val FEW = 5
