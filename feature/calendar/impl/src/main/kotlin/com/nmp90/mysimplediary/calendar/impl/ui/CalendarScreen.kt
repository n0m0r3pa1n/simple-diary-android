package com.nmp90.mysimplediary.calendar.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.calendar.impl.R
import com.nmp90.mysimplediary.richtext.EntryLines
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.Badge
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.dayText
import com.nmp90.mysimplediary.ui.firstWeekday
import com.nmp90.mysimplediary.ui.weekdayText
import com.nmp90.mysimplediary.ui.monthText
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Where a touch on the calendar leads. */
internal class CalendarWays(val onMonth: (Int) -> Unit = {}, val onTracker: (String) -> Unit = {}, val onChoose: (LocalDate) -> Unit = {}, val onDay: (LocalDate) -> Unit = {}, val onOpen: (Long) -> Unit = {}, val onTag: (String) -> Unit = {}, val onWrite: (LocalDate) -> Unit = {}, val onSearch: () -> Unit = {}, val onMemories: () -> Unit = {})

@Composable internal fun CalendarRoute(onDay: (LocalDate) -> Unit, onOpen: (Long) -> Unit, onTag: (String) -> Unit, onWrite: (LocalDate) -> Unit, onSearch: () -> Unit, onMemories: (Boolean) -> Unit, model: CalendarViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { CalendarScreen(it, CalendarWays(model::go, model::colorBy, model::choose, onDay, onOpen, onTag, onWrite, onSearch, { onMemories(it.plus) })) }
}

@Composable internal fun CalendarScreen(state: CalendarState, ways: CalendarWays) = Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Box {
        Corner(Scene.Garden, Modifier.matchParentSize())
        Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 112.dp).padding(start = 4.dp, top = 12.dp), verticalAlignment = Alignment.Top) { Text(stringResource(R.string.calendar_title), Modifier.weight(1f).padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium); IconButton(ways.onSearch, Modifier.size(48.dp)) { Icon(DiaryIcons.Search, stringResource(R.string.calendar_search)) } }
            Month(state, ways)
            if (state.memories > 0) DiaryCard { DiaryRow(stringResource(R.string.memories_title), detail = pluralStringResource(R.plurals.memories_count, state.memories, state.memories), icon = DiaryIcons.Recent, onClick = ways.onMemories) { if (!state.plus) Badge(stringResource(R.string.memories_plus)) } }
            Chosen(state, ways)
            Box(Modifier.size(8.dp))
        }
    } }
}

@Composable private fun Month(state: CalendarState, ways: CalendarWays) = Surface(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 3.dp) {
    Column(Modifier.padding(10.dp), Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({ ways.onMonth(-1) }, Modifier.size(48.dp)) { Icon(DiaryIcons.Earlier, stringResource(R.string.calendar_earlier)) }
            Text(monthText(state.month), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            IconButton({ ways.onMonth(1) }, Modifier.size(48.dp), enabled = state.month < monthOf(state.today)) { Icon(DiaryIcons.Next, stringResource(R.string.calendar_later)) }
        }
        if (state.trackers.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(), Arrangement.spacedBy(6.dp)) { for (t in state.trackers) {
            val on = t.id == state.tracker
            Row(Modifier.clip(CircleShape).background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).selectable(on, role = Role.RadioButton) { ways.onTracker(t.id) }.heightIn(min = 48.dp).padding(start = 8.dp, end = 14.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { Face(Character.of(t.character) ?: Character.Cat, Level.Good, tint = t.tint, size = 30.dp); Text(t.name.text(), color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium) }
        } }
        Days(state, ways.onChoose)
        if (state.tracker != null) FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp).clearAndSetSemantics {}, Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) { for (l in Level.entries) Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(Diary.colors.moods[l.ordinal], CircleShape)); Text(stringResource(l.title), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall) } }
    }
}

@Composable private fun Days(state: CalendarState, onChoose: (LocalDate) -> Unit) {
    val begins = firstWeekday()
    Row(Modifier.clearAndSetSemantics {}) { for (i in 0..6) Text(weekdayText(begins.plus(i.toLong())), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) }
    val before = (state.month.dayOfWeek.isoDayNumber - begins.value + 7) % 7; val count = state.month.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
    Column(Modifier.selectableGroup()) { for (week in (List<Int?>(before) { null } + (1..count)).chunked(7)) Row { for (d in week) if (d == null) Box(Modifier.weight(1f)) else Cell(LocalDate(state.month.year, state.month.month, d), state, Modifier.weight(1f), onChoose); repeat(7 - week.size) { Box(Modifier.weight(1f)) } } }
}

/** A day in the color of how it was. The words for it are said as well, because a color is not for everyone. */
@Composable private fun Cell(day: LocalDate, state: CalendarState, modifier: Modifier, onChoose: (LocalDate) -> Unit) {
    val (notes, level) = state.days[day] ?: (0 to null); val come = day <= state.today; val on = day == state.chosen; val ink = MaterialTheme.colorScheme
    val fill = level?.let { Diary.colors.moods[it - 1] }; val number = when { fill != null -> if (fill.luminance() > .3f) DARK else LIGHT; come -> ink.onSurface; else -> ink.onSurfaceVariant.copy(alpha = .5f) }
    val said = listOfNotNull(dayText(day, year = true), level?.let { stringResource(Level.of(it)!!.title) }, if (notes > 0) pluralStringResource(R.plurals.calendar_entries, notes, notes) else null).joinToString(", ")
    Box(modifier.heightIn(min = 48.dp).clip(CircleShape).selectable(on, enabled = come, role = Role.RadioButton) { onChoose(day) }.semantics(mergeDescendants = true) { contentDescription = said }, Alignment.Center) {
        val ring = when { on -> Modifier.border(2.dp, ink.onSurface, CircleShape); day == state.today -> Modifier.border(2.dp, ink.primary, CircleShape); else -> Modifier }
        Box(Modifier.size(44.dp).then(ring).padding(3.dp).background(fill ?: Color.Transparent, CircleShape), Alignment.Center) { Text("${day.day}", Modifier.clearAndSetSemantics {}, color = number, style = MaterialTheme.typography.labelMedium, softWrap = false) }
        if (notes > 0 && level == null) Box(Modifier.align(Alignment.BottomCenter).offset(y = (-6).dp).size(5.dp).background(ink.primary, CircleShape))
    }
}
// The moods are the same in every look, and so are the numbers on them.
private val DARK get() = com.nmp90.mysimplediary.ui.OnMood.first
private val LIGHT get() = com.nmp90.mysimplediary.ui.OnMood.second

/** The day that is pressed: what it says, or a way to write for it. */
@Composable private fun Chosen(state: CalendarState, ways: CalendarWays) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { ways.onDay(state.chosen) }.heightIn(min = 48.dp).padding(horizontal = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text(dayText(state.chosen), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium); Icon(DiaryIcons.Next, null, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (state.entries.isNotEmpty()) EntryLines(state.entries.take(3), ways.onOpen, ways.onTag)
    else Surface({ ways.onWrite(state.chosen) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) { Row(Modifier.heightIn(min = 64.dp).padding(horizontal = 18.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Icon(DiaryIcons.Pen, null, Modifier.size(20.dp), MaterialTheme.colorScheme.primary); Text(stringResource(R.string.calendar_write), style = MaterialTheme.typography.bodyLarge) } }
}
