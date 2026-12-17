package com.nmp90.mysimplediary.insights.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.insights.impl.R
import com.nmp90.mysimplediary.insights.impl.domain.Side
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.shortDayText
import com.nmp90.mysimplediary.ui.weekdayText
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** Read out as one thing. */
internal fun Modifier.semanticsTogether() = semantics(mergeDescendants = true) {}

/** A column for each day. A day without a mark is a gap, for it was not a bad one. For those who do not see it, it is one sentence. */
@Composable internal fun Chart(days: List<Pair<LocalDate, Double?>>, today: LocalDate, mostly: String?) {
    val marked = days.count { it.second != null }; val said = stringResource(R.string.insights_chart_said, marked, days.size) + (mostly?.let { ". $it" } ?: "")
    Column(Modifier.clearAndSetSemantics { contentDescription = said }, Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(110.dp), Arrangement.spacedBy(2.dp), Alignment.Bottom) { for ((_, l) in days) Box(Modifier.weight(1f).fillMaxHeight(if (l == null) .02f else (l / 5).toFloat()).background(if (l == null) MaterialTheme.colorScheme.outlineVariant else Diary.colors.moods[Trackers.level(l) - 1], RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))) }
        Row { for ((i, d) in listOf(days.first(), days[days.size / 2], days.last()).withIndex()) Text(shortDayText(d.first, today).substringAfter(", "), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, textAlign = when (i) { 0 -> TextAlign.Start; 1 -> TextAlign.Center; else -> TextAlign.End }) }
    }
}

/** The seven days of a week with how they usually are. One that has too few days is a gap. */
@Composable internal fun WeekChart(week: Map<DayOfWeek, Side>, hardest: DayOfWeek, begins: java.time.DayOfWeek) {
    val order = (0..6).map { DayOfWeek(begins.plus(it.toLong()).value) }; val said = order.mapNotNull { d -> week[d]?.let { "${weekdayText(d.java(), whole = true)}: ${levelText(Trackers.level(it.average)).lowercase()}" } }.joinToString(", ")
    Column(Modifier.clearAndSetSemantics { contentDescription = said }, Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(64.dp), Arrangement.spacedBy(6.dp), Alignment.Bottom) { for (d in order) { val s = week[d]; Box(Modifier.weight(1f).fillMaxHeight(if (s == null) .04f else (s.average / 5).toFloat()).background(if (s == null) MaterialTheme.colorScheme.outlineVariant else if (d == hardest) Diary.colors.moods[1] else MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))) } }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (d in order) Text(weekdayText(d.java()), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) }
    }
}

/** How the days divide among the faces, from the best. */
@Composable internal fun Shares(levels: List<Int>) = Row(Modifier.fillMaxWidth().height(18.dp).padding(vertical = 1.dp), Arrangement.spacedBy(3.dp)) { for (l in 5 downTo 1) if (levels[l - 1] > 0) Box(Modifier.weight(levels[l - 1].toFloat()).fillMaxHeight().background(Diary.colors.moods[l - 1], RoundedCornerShape(5.dp))) }
