package com.nmp90.mysimplediary.insights.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.insights.impl.R
import com.nmp90.mysimplediary.insights.impl.domain.Finding
import com.nmp90.mysimplediary.insights.impl.domain.Side
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.monthText
import com.nmp90.mysimplediary.ui.weekdayText
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus

/** A line with a length. [level] gives it the color of a face; without one it is only a count. */
internal class Bar(val label: String, val share: Float, val level: Int?, val said: String)

internal fun kotlinx.datetime.DayOfWeek.java() = java.time.DayOfWeek.of(isoDayNumber)
private val Side.level get() = Trackers.level(average)
@Composable internal fun levelText(level: Int) = stringResource(Level.of(level)!!.title)
@Composable private fun bar(label: String, side: Side) = Bar(label, (side.average / 5).toFloat(), side.level, levelText(side.level))

/** Says what goes with what, and never that one makes the other. */
@Composable internal fun Finding.title(): String = when (this) {
    is Finding.Sleep -> stringResource(if (bad.average < good.average) R.string.finding_sleep_lower else R.string.finding_sleep_higher)
    is Finding.Tag -> stringResource(if (with.average > without.average) R.string.finding_tag_better else R.string.finding_tag_lower, tag)
    is Finding.Weekday -> stringResource(R.string.finding_weekday, weekdayText(hardest.java(), whole = true))
    is Finding.Person -> stringResource(R.string.finding_person, tag); is Finding.Theme -> stringResource(R.string.finding_theme, tag)
    is Finding.Month -> monthText(month).let { stringResource(if (now.average > before.average) R.string.finding_month_better else R.string.finding_month_harder, it.substringBefore(' '), monthText(month.minus(1, DateTimeUnit.MONTH)).substringBefore(' ')) }
}

/** In a few words, for the first screen. */
@Composable internal fun Finding.short(): Bar = when (this) {
    is Finding.Sleep -> Bar(stringResource(R.string.finding_bad_night), (bad.average / 5).toFloat(), bad.level, stringResource(R.string.finding_days_are, levelText(bad.level).lowercase()))
    is Finding.Tag -> Bar(tag, (with.average / 5).toFloat(), with.level, stringResource(R.string.finding_days_are, levelText(with.level).lowercase()))
    is Finding.Weekday -> week.getValue(hardest).let { Bar(weekdayText(hardest.java(), whole = true), (it.average / 5).toFloat(), it.level, stringResource(R.string.finding_days_are, levelText(it.level).lowercase())) }
    is Finding.Person -> Bar(tag, 1f, null, pluralStringResource(R.plurals.finding_entries, now, now)); is Finding.Theme -> Bar(tag, 1f, null, pluralStringResource(R.plurals.finding_entries, top[0].second, top[0].second))
    is Finding.Month -> Bar(monthText(month).substringBefore(' '), (now.average / 5).toFloat(), now.level, stringResource(R.string.finding_days_are, levelText(now.level).lowercase()))
}

@Composable internal fun Finding.bars(): List<Bar> = when (this) {
    is Finding.Sleep -> listOf(bar(stringResource(R.string.finding_good_night), good), bar(stringResource(R.string.finding_bad_night), bad))
    is Finding.Tag -> listOf(bar(stringResource(R.string.finding_with, tag), with), bar(stringResource(R.string.finding_without), without))
    is Finding.Weekday -> emptyList()
    is Finding.Person -> listOf(Bar(monthText(month).substringBefore(' '), 1f, null, "$now"), Bar(monthText(month.minus(1, DateTimeUnit.MONTH)).substringBefore(' '), before / now.toFloat(), null, "$before"))
    is Finding.Theme -> top.map { (t, n) -> Bar(t, n / top[0].second.toFloat(), null, "$n") }
    is Finding.Month -> listOf(bar(monthText(month).substringBefore(' '), now), bar(monthText(month.minus(1, DateTimeUnit.MONTH)).substringBefore(' '), before))
}

/** What it was counted from. */
@Composable internal fun Finding.from(): String = when (this) {
    is Finding.Sleep -> stringResource(R.string.finding_from_sleep, bad.days, good.days); is Finding.Tag -> stringResource(R.string.finding_from_tag, with.days, without.days)
    is Finding.Weekday -> week.getValue(hardest).days.let { pluralStringResource(R.plurals.finding_from_days, it, it) }; is Finding.Person -> pluralStringResource(R.plurals.finding_entries, now, now); is Finding.Theme -> pluralStringResource(R.plurals.finding_entries, top[0].second, top[0].second)
    is Finding.Month -> stringResource(R.string.finding_from_month, now.days, before.days)
}

@Composable internal fun Bars(bars: List<Bar>) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { for (b in bars) {
    val color = b.level?.let { Diary.colors.moods[it - 1] } ?: MaterialTheme.colorScheme.primary
    // With large letters the words stand above the line, so that neither is squeezed.
    if (LocalDensity.current.fontScale > 1.3f) Column(Modifier.semanticsTogether()) { Row { Text(b.label, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium); Text(b.said, style = MaterialTheme.typography.bodySmall) }; Line(b.share, color, Modifier.fillMaxWidth()) }
    else Row(Modifier.semanticsTogether(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Text(b.label, Modifier.width(104.dp), style = MaterialTheme.typography.labelMedium, maxLines = 2); Line(b.share, color, Modifier.weight(1f)); Text(b.said, Modifier.width(92.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End) }
} }
@Composable private fun Line(share: Float, color: Color, modifier: Modifier) = Box(modifier.padding(vertical = 2.dp).height(10.dp).background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)) { Box(Modifier.fillMaxWidth(share.coerceIn(.04f, 1f)).height(10.dp).background(color, CircleShape)) }
