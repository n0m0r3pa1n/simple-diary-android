package com.nmp90.mysimplediary.journal.impl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.HouseAt
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.journal.impl.R
import com.nmp90.mysimplediary.journal.impl.domain.DayPart
import com.nmp90.mysimplediary.notes.api.domain.PinnedNote
import com.nmp90.mysimplediary.richtext.DayFaces
import com.nmp90.mysimplediary.richtext.EntryCard
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.richtext.EntryLines
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.SectionTitle
import com.nmp90.mysimplediary.ui.dayText
import com.nmp90.mysimplediary.ui.monthText
import com.nmp90.mysimplediary.ui.pastDayText
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.datetime.LocalDate

/** Where a touch on the journal leads. */
internal class JournalWays(val onWrite: () -> Unit = {}, val onOpen: (Long) -> Unit = {}, val onTrack: (String) -> Unit = {}, val onTrackers: () -> Unit = {}, val onDay: (LocalDate) -> Unit = {}, val onTag: (String) -> Unit = {}, val onSearch: () -> Unit = {}, val onBringBack: () -> Unit = {}, val onTell: () -> Unit = {})

@Composable internal fun JournalRoute(ways: JournalWays, model: JournalViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle(); val earlier = model.earlier.collectAsLazyPagingItems()
    state?.let { JournalScreen(it, earlier, ways) }
}

@Composable internal fun JournalScreen(state: JournalState, earlier: LazyPagingItems<JournalItem>, ways: JournalWays, list: LazyListState = rememberLazyListState()) {
    // What stands before the earlier days: the house with the writing card, what is in sight, and today.
    val before = 1 + (if (state.pinned.isEmpty()) 0 else 1) + (if (state.soFar.isEmpty()) 0 else 1) + (if (state.first) 1 else 0)
    val away by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item("house") { Top(state, ways) }
            if (state.pinned.isNotEmpty()) item("pinned") { Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp)) { SectionTitle(stringResource(R.string.journal_in_sight)); for (p in state.pinned) Pinned(p) { ways.onOpen(p.note.id) } } }
            if (state.soFar.isNotEmpty()) item("today") { Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp)) { SectionTitle(stringResource(R.string.journal_so_far)); EntryLines(state.soFar, ways.onOpen, ways.onTag) } }
            if (state.first) item("first") { FirstDay(state, ways.onBringBack) }
            items(earlier.itemCount, earlier.itemKey { if (it is JournalItem.Day) "day ${it.day}" else "entry ${(it as JournalItem.Entry).entry.id}" }, { if (earlier.peek(it) is JournalItem.Day) 0 else 1 }) { i ->
                when (val item = earlier[i]) {
                    is JournalItem.Day -> DayLine(item.day, state, ways.onDay)
                    is JournalItem.Entry -> EntryCard(item.entry, { ways.onOpen(item.entry.id) }, ways.onTag, Modifier.padding(horizontal = 16.dp))
                    null -> Unit
                }
            }
        }
        AnimatedVisibility(away, enter = fadeIn(), exit = fadeOut()) {
            val day = earlier.takeIf { it.itemCount > 0 }?.peek((list.firstVisibleItemIndex - before).coerceIn(0, earlier.itemCount - 1))?.let { if (it is JournalItem.Day) it.day else (it as JournalItem.Entry).entry.day }
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).statusBarsPadding().heightIn(min = 64.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(monthText(if (list.firstVisibleItemIndex >= before && day != null) day else state.today, state.today), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineMedium); Search(ways.onSearch) }
        }
        AnimatedVisibility(away, Modifier.align(Alignment.BottomEnd).padding(16.dp), enter = fadeIn(), exit = fadeOut()) {
            Surface(ways.onWrite, shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primary, shadowElevation = 4.dp) { Row(Modifier.heightIn(min = 56.dp).padding(start = 18.dp, end = 22.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Icon(DiaryIcons.Pen, null, Modifier.size(22.dp)); Text(stringResource(R.string.journal_write), style = MaterialTheme.typography.labelLarge) } }
        }
    }
}

@Composable private fun Search(onSearch: () -> Unit) = IconButton(onSearch, Modifier.size(48.dp)) { Icon(DiaryIcons.Search, stringResource(R.string.journal_search)) }

@Composable private fun Top(state: JournalState, ways: JournalWays) = Box {
    HouseAt(Place.entries.firstOrNull { it.id == state.place } ?: Place.Hills, Modifier.fillMaxWidth().aspectRatio(390f / 236f))
    Column {
        // The card lies on the foot of the hill, wherever the status bar ends.
        Row(Modifier.fillMaxWidth().heightIn(min = 186.dp).statusBarsPadding().padding(start = 20.dp, top = 12.dp, end = 12.dp, bottom = 12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(when (state.part) { DayPart.Morning -> R.string.journal_morning; DayPart.Afternoon -> R.string.journal_afternoon; DayPart.Evening -> R.string.journal_evening; DayPart.Night -> R.string.journal_night }), style = MaterialTheme.typography.bodyMedium)
                Text(dayText(state.today), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            }
            Search(ways.onSearch)
        }
        Surface(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), RoundedCornerShape(26.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 4.dp) {
            Column(Modifier.padding(bottom = 12.dp)) {
                Row(Modifier.padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f).clickable(role = Role.Button, onClick = ways.onWrite).heightIn(min = 68.dp).padding(horizontal = 18.dp), Alignment.CenterStart) { Text(stringResource(R.string.journal_what), color = MaterialTheme.colorScheme.onSurfaceVariant, style = EntryFont.Friendly.text(20)) }
                    Surface(ways.onTell, shape = CircleShape, color = MaterialTheme.colorScheme.primary) { Box(Modifier.size(50.dp), Alignment.Center) { Icon(DiaryIcons.Microphone, stringResource(R.string.journal_tell), Modifier.size(22.dp)) } } }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    for (t in state.trackers) Surface({ ways.onTrack(t.id) }, shape = CircleShape, color = Diary.colors.soft, contentColor = MaterialTheme.colorScheme.onSurface) { Row(Modifier.heightIn(min = 48.dp).padding(start = 5.dp, end = 12.dp), Arrangement.spacedBy(3.dp), Alignment.CenterVertically) { Face(Character.of(t.character) ?: Character.Cat, Level.Good, tint = t.tint, size = 31.dp); Text(t.name.text(), style = MaterialTheme.typography.labelMedium) } }
                    val choose = stringResource(R.string.journal_trackers)
                    Surface(ways.onTrackers, Modifier.semantics { contentDescription = choose }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) { Box(Modifier.size(48.dp), Alignment.Center) { Icon(DiaryIcons.Plus, null, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant) } }
                }
            }
        }
    }
}

@Composable private fun Pinned(p: PinnedNote, onOpen: () -> Unit) = Surface(onOpen, Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) {
    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), Arrangement.spacedBy(9.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text(p.title, Modifier.weight(1f).alignByBaseline(), style = MaterialTheme.typography.titleSmall); if (p.total > 0) Text(stringResource(R.string.journal_of, p.done, p.total), Modifier.alignByBaseline(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
        if (p.total > 0) LinearProgressIndicator({ p.done / p.total.toFloat() }, Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {}, color = MaterialTheme.colorScheme.primary, trackColor = Diary.colors.hairline, gapSize = 0.dp, drawStopIndicator = {})
        val next = p.next; if (next != null) Text(stringResource(R.string.journal_next, next), style = EntryFont.Friendly.text(16)) else if (p.total > 0) Text(stringResource(R.string.journal_all_done), style = EntryFont.Friendly.text(16))
    }
}

@Composable private fun FirstDay(state: JournalState, onBringBack: () -> Unit) = Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
    Face(Character.Cat, Level.Great, size = 120.dp)
    Text(stringResource(R.string.journal_first), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    val names = state.trackers.map { it.name.text() }
    Text(if (names.isEmpty()) stringResource(R.string.journal_first_words) else stringResource(R.string.journal_first_faces, if (names.size == 1) names[0] else names.dropLast(1).joinToString(", ") + " " + stringResource(R.string.journal_or) + " " + names.last()), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    TextButton(onBringBack, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.journal_bring_back)) }
}

@Composable private fun DayLine(day: LocalDate, state: JournalState, onDay: (LocalDate) -> Unit) = Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onDay(day) }.heightIn(min = 48.dp).padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    Text(pastDayText(day, state.today), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium); state.faces[day]?.let { DayFaces(it) }
}
