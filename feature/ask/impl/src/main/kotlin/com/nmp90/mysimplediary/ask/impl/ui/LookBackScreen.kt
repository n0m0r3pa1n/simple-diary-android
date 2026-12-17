package com.nmp90.mysimplediary.ask.impl.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.ask.impl.R
import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.insights.api.domain.Span
import com.nmp90.mysimplediary.richtext.EntryLines
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.ChoiceBar
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.SheetOver
import com.nmp90.mysimplediary.ui.SheetPage
import com.nmp90.mysimplediary.ui.dayText
import com.nmp90.mysimplediary.ui.monthText
import com.nmp90.mysimplediary.ui.pastDayText
import com.nmp90.mysimplediary.ui.shortDayText
import com.nmp90.mysimplediary.ui.text
import com.nmp90.mysimplediary.ui.weekdayText
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

internal class LookBackWays(val onBack: () -> Unit = {}, val onSpan: (Span) -> Unit = {}, val onMove: (Int) -> Unit = {}, val onTag: (String) -> Unit = {}, val onWhole: () -> Unit = {}, val onKeep: (String) -> Unit = {}, val onOpen: (Long) -> Unit = {}, val onAsk: () -> Unit = {})

@Composable internal fun LookBackRoute(onBack: () -> Unit, onOpen: (Long) -> Unit, onAsk: () -> Unit, model: LookBackViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { LookBackScreen(it, LookBackWays(onBack, model::span, model::move, model::toggle, model::wholeDiary, { t -> model.keep(t, onOpen) }, onOpen, onAsk)) }
}

/** The corner by the window: above is the picture, below a sheet of paper with what can be told without any AI. */
@Composable internal fun LookBackScreen(state: LookBackState, ways: LookBackWays) {
    var choosing by rememberSaveable { mutableStateOf(false) }; val roomy = LocalDensity.current.fontScale <= 1.3f
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { Box {
                if (roomy) Corner(Scene.NookLookBack, Modifier.matchParentSize())
                Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) { BackButton(ways.onBack) }
                        Surface({ choosing = true }, Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) { Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Text(if (state.tags.isEmpty()) stringResource(R.string.back_whole) else state.tags.joinToString(" "), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelMedium, maxLines = 2); Icon(DiaryIcons.Down, null, Modifier.size(18.dp)) } }
                    }
                    if (roomy) Box(Modifier.height(172.dp))
                    ChoiceBar(Span.entries, state.period.span, ways.onSpan) { stringResource(when (it) { Span.Day -> R.string.back_day; Span.Week -> R.string.back_week; Span.Month -> R.string.back_month }) }
                    Paper(state, ways)
                    for ((day, entries) in state.entries.groupBy { it.day }) { if (state.period.span != Span.Day) Text(pastDayText(day, state.today), Modifier.padding(start = 4.dp).semantics { heading() }, style = MaterialTheme.typography.titleSmall); EntryLines(entries, ways.onOpen, null) }
                    Box(Modifier.size(8.dp))
                }
            } }
            val review = state.review; if (review != null) { val text = "# ${periodText(state.period, state.today)}\n" + (state.said?.takeIf { !state.writing } ?: review.said())
                Column(Modifier.padding(16.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) { MainButton(stringResource(R.string.back_keep), { ways.onKeep(text) }, enabled = !state.writing); TextButton(ways.onAsk, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ask_about_it)) } } }
        }
    }
    if (choosing) SheetOver({ choosing = false }) { TagsSheet(state.tags, state.known, ways.onTag, ways.onWhole) }
}

@Composable private fun Review.said() = (listOf(title) + sentences).map { it.text() }.joinToString(" ")
@Composable internal fun periodText(p: Period, today: LocalDate): String = when (p.span) { Span.Day -> dayText(p.from, year = p.from.year != today.year); Span.Month -> monthText(p.from, today); Span.Week -> stringResource(R.string.back_between, shortDayText(p.from, today), shortDayText(p.to, today)) }

@Composable private fun Paper(state: LookBackState, ways: LookBackWays) = Surface(Modifier.fillMaxWidth(), RoundedCornerShape(8.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 4.dp) { Column(Modifier.padding(bottom = 18.dp), Arrangement.spacedBy(8.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton({ ways.onMove(-1) }, Modifier.size(48.dp)) { Icon(DiaryIcons.Earlier, stringResource(R.string.back_earlier)) }
        Text(periodText(state.period, state.today), Modifier.weight(1f).semantics { heading() }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        IconButton({ ways.onMove(1) }, Modifier.size(48.dp), enabled = !state.last) { Icon(DiaryIcons.Next, stringResource(R.string.back_later)) }
    }
    Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(10.dp)) {
        val r = state.review
        if (r == null) Text(stringResource(if (state.tags.isEmpty()) R.string.back_nothing else R.string.back_nothing_with), style = MaterialTheme.typography.titleMedium)
        else {
            val (title, rest) = state.said?.let(::headline) ?: (r.title.text() to r.sentences.map { it.text() }.joinToString(" "))
            Text(title, style = MaterialTheme.typography.headlineSmall); if (rest.isNotEmpty()) Text(rest, style = MaterialTheme.typography.bodyLarge)
            if (r.period.span != Span.Day && r.marked > 1) Path(r)
            Text(if (state.said != null) stringResource(R.string.ask_by_ai) else pluralStringResource(R.plurals.back_counted, r.words, r.words), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
} }

/** The days as a line of lights, higher when they were better. Days without a mark are passed over. */
@Composable internal fun Path(r: Review) {
    val moods = Diary.colors.moods; val line = MaterialTheme.colorScheme.outline; val said = r.days.mapNotNull { (d, l) -> l?.let { "${if (r.period.span == Span.Week) weekdayText(java.time.DayOfWeek.of(d.dayOfWeek.isoDayNumber), whole = true) else "${d.day}"}: ${stringResource(Level.of(Trackers.level(it))!!.title).lowercase()}" } }.joinToString(", ")
    Column(Modifier.clearAndSetSemantics { contentDescription = said }, Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.fillMaxWidth().height(72.dp)) {
            val step = size.width / r.days.size; val at = r.days.mapIndexedNotNull { i, (_, l) -> l?.let { Offset(step * (i + .5f), size.height * (.9f - .8f * ((it - 1) / 4).toFloat())) to Trackers.level(it) } }
            drawPath(androidx.compose.ui.graphics.Path().apply { at.forEachIndexed { i, (p, _) -> if (i == 0) moveTo(p.x, p.y) else { val q = at[i - 1].first; cubicTo((q.x + p.x) / 2, q.y, (q.x + p.x) / 2, p.y, p.x, p.y) } } }, line, style = Stroke(1.5.dp.toPx()))
            val dot = minOf(step * .42f, 8.dp.toPx()); for ((p, l) in at) { drawCircle(moods[l - 1].copy(alpha = .3f), dot * 1.6f, p); drawCircle(moods[l - 1], dot, p) }
        }
        if (r.period.span == Span.Week) Row { for ((d, _) in r.days) Text(weekdayText(java.time.DayOfWeek.of(d.dayOfWeek.isoDayNumber)), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) }
        else Row { for ((i, t) in listOf(1, 15, r.days.size).withIndex()) Text("$t", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = when (i) { 0 -> TextAlign.Start; 1 -> TextAlign.Center; else -> TextAlign.End }) }
    }
}

/** Only entries that have everything chosen here are looked at. */
@Composable internal fun TagsSheet(tags: Set<String>, known: List<String>, onTag: (String) -> Unit, onWhole: () -> Unit) = SheetPage(stringResource(R.string.back_about)) {
    if (known.isEmpty()) Text(stringResource(R.string.back_no_tags), style = MaterialTheme.typography.bodyLarge)
    FlowRow(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        FilterChip(tags.isEmpty(), onWhole, { Text(stringResource(R.string.back_whole)) }, Modifier.heightIn(min = 48.dp)); for (t in known) FilterChip(t in tags, { onTag(t) }, { Text(t) }, Modifier.heightIn(min = 48.dp))
    }
}
