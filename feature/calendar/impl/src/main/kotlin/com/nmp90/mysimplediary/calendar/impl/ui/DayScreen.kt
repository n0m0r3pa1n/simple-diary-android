package com.nmp90.mysimplediary.calendar.impl.ui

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.calendar.api.ui.DayKey
import com.nmp90.mysimplediary.calendar.impl.R
import com.nmp90.mysimplediary.richtext.EntryLines
import com.nmp90.mysimplediary.richtext.ShownFace
import com.nmp90.mysimplediary.richtext.said
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.dayText
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.datetime.LocalDate

@Composable internal fun DayRoute(key: DayKey, onBack: () -> Unit, onOpen: (Long) -> Unit, onTag: (String) -> Unit, onWrite: (LocalDate) -> Unit, model: DayViewModel = assistedMetroViewModel<DayViewModel, DayViewModel.Factory> { create(key) }) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { DayScreen(it, onBack, model::go, onOpen, onTag) { onWrite(it.day) } }
}

@Composable internal fun DayScreen(state: DayState, onBack: () -> Unit, onGo: (Int) -> Unit, onOpen: (Long) -> Unit, onTag: (String) -> Unit, onWrite: () -> Unit) = Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    if (LocalDensity.current.fontScale <= 1.3f) Corner(Scene.Day, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack); Text(dayText(state.day, year = state.day.year != state.today.year), Modifier.weight(1f).padding(horizontal = 4.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            IconButton({ onGo(-1) }, Modifier.size(48.dp)) { Icon(DiaryIcons.Earlier, stringResource(R.string.day_before)) }
            IconButton({ onGo(1) }, Modifier.size(48.dp), enabled = state.day < state.today) { Icon(DiaryIcons.Next, stringResource(R.string.day_after)) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
            if (state.faces.isNotEmpty()) DiaryCard { FlowRow(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.SpaceEvenly, Arrangement.spacedBy(10.dp)) { for (f in state.faces) Column(Modifier.widthIn(min = 72.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { ShownFace(f, 62); Text(f.said(), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) } } }
            if (state.entries.isEmpty()) DiaryCard { Text(stringResource(if (state.day == state.today) R.string.day_today_empty else R.string.day_empty), Modifier.padding(vertical = 18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge) } else EntryLines(state.entries, onOpen, onTag)
            Box(Modifier.size(8.dp))
        }
        MainButton(stringResource(R.string.day_add), onWrite, Modifier.padding(16.dp).navigationBarsPadding())
    }
}
