package com.nmp90.mysimplediary.insights.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.insights.impl.R
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.ui.Badge
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.monthText
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.text.NumberFormat

internal class InsightsWays(val onTracker: (String) -> Unit = {}, val onFindings: () -> Unit = {}, val onLookBack: () -> Unit = {}, val onPlus: () -> Unit = {})

@Composable internal fun InsightsRoute(onFindings: () -> Unit, onLookBack: () -> Unit, onPlus: () -> Unit, model: InsightsViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { InsightsScreen(it, InsightsWays(model::choose, onFindings, onLookBack, onPlus)) }
}

@Composable internal fun InsightsScreen(state: InsightsState, ways: InsightsWays) = Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Box {
        val roomy = LocalDensity.current.fontScale <= 1.3f; if (roomy) Corner(Scene.Plants, Modifier.matchParentSize())
        Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.insights_title), Modifier.padding(start = 4.dp, top = 20.dp, bottom = if (roomy) 62.dp else 8.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            if (state.plus && state.chart.isNotEmpty()) Span(state, ways.onTracker)
            Numbers(state); if (state.tracker != null) Month(state, state.tracker)
            if (!state.plus) Locked(state, ways.onPlus) else { Noticed(state, ways.onFindings); state.review?.let { Week(it, ways.onLookBack) } }
            Box(Modifier.size(8.dp))
        }
    } }
}

@Composable private fun Span(state: InsightsState, onTracker: (String) -> Unit) = DiaryCard { Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
    val mostly = state.mostly?.let { stringResource(R.string.insights_mostly, levelText(it).lowercase()) }
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) { Text(stringResource(R.string.insights_span), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall); if (mostly != null) Text(mostly, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(), Arrangement.spacedBy(6.dp)) { for (t in state.trackers) { val on = t.id == state.tracker?.id
        Row(Modifier.clip(CircleShape).background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).selectable(on, role = Role.RadioButton) { onTracker(t.id) }.heightIn(min = 48.dp).padding(start = 8.dp, end = 14.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { Face(Character.of(t.character) ?: Character.Cat, Level.Good, tint = t.tint, size = 30.dp); Text(t.name.text(), color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium) }
    } }
    Chart(state.chart, state.today, mostly)
} }

@Composable private fun Numbers(state: InsightsState) {
    val n = state.numbers; val all = listOf(n.streak to pluralStringResource(R.plurals.insights_streak, n.streak), n.entriesThisMonth to pluralStringResource(R.plurals.insights_month, n.entriesThisMonth), n.words to pluralStringResource(R.plurals.insights_words, n.words)); val format = NumberFormat.getIntegerInstance(androidx.compose.ui.platform.LocalConfiguration.current.locales[0])
    @Composable fun one(number: Int, words: String, modifier: Modifier) = Surface(modifier, RoundedCornerShape(22.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) { Column(Modifier.semanticsTogether().padding(12.dp)) { Text(format.format(number), style = MaterialTheme.typography.headlineSmall); Text(words, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) } }
    if (LocalDensity.current.fontScale > 1.3f) for ((i, w) in all) one(i, w, Modifier.fillMaxWidth()) else Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) { for ((i, w) in all) one(i, w, Modifier.weight(1f).fillMaxHeight()) }
}

@Composable private fun Month(state: InsightsState, tracker: Tracker) = DiaryCard { Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
    Text(stringResource(R.string.insights_so_far, monthText(state.today, state.today)), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
    Row { for (l in Level.entries) { val n = state.faces[l.ordinal]; Column(Modifier.weight(1f).semanticsTogether(), horizontalAlignment = Alignment.CenterHorizontally) { Face(Character.of(tracker.character) ?: Character.Cat, l, tint = tracker.tint, size = 44.dp); Text("$n", style = MaterialTheme.typography.titleMedium); Text(stringResource(l.title), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) } } }
} }

/** What Plus would look through. With too few days it says how many are left, for nobody should pay for an empty page. */
@Composable private fun Locked(state: InsightsState, onPlus: () -> Unit) = Surface(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp), MaterialTheme.colorScheme.tertiaryContainer) { Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
    Row(verticalAlignment = Alignment.Top) { Text(stringResource(R.string.insights_what_goes), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium); if (state.missing == 0) Badge(stringResource(R.string.insights_plus)) }
    Column(Modifier.clearAndSetSemantics {}, Arrangement.spacedBy(7.dp)) { for ((a, b) in listOf(.22f to .82f, .17f to .6f, .26f to .34f)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { val c = MaterialTheme.colorScheme.tertiary; Box(Modifier.weight(a).height(9.dp).background(c.copy(alpha = .3f), CircleShape)); Box(Modifier.weight(1 - a).height(9.dp).background(c.copy(alpha = .15f), CircleShape)) { Box(Modifier.fillMaxWidth(b).height(9.dp).background(c.copy(alpha = .6f), CircleShape)) } } }
    if (state.missing > 0) Text(pluralStringResource(R.plurals.insights_missing, state.missing, state.missing), style = MaterialTheme.typography.bodyMedium)
    else { Text(pluralStringResource(R.plurals.insights_locked, state.marked, state.marked), style = MaterialTheme.typography.bodyMedium); Button(onPlus, Modifier.fillMaxWidth().heightIn(min = 52.dp), colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.onTertiary)) { Text(stringResource(R.string.insights_see_plus), style = MaterialTheme.typography.labelLarge) } }
} }

@Composable private fun Noticed(state: InsightsState, onAll: () -> Unit) = DiaryCard { Column(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { Text(stringResource(R.string.findings_title), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall); if (state.findings.isNotEmpty()) TextButton(onAll, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.insights_see_all)) } }
    if (state.missing > 0) Text(pluralStringResource(R.plurals.insights_missing, state.missing, state.missing), style = MaterialTheme.typography.bodyMedium)
    else if (state.findings.isEmpty()) Text(stringResource(R.string.findings_none), style = MaterialTheme.typography.bodyMedium) else Bars(state.findings.take(3).map { it.short() })
    Box(Modifier.size(2.dp))
} }

@Composable private fun Week(review: Review, onLookBack: () -> Unit) = Surface(onLookBack, Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.tertiaryContainer) { Column(Modifier.padding(16.dp), Arrangement.spacedBy(6.dp)) {
    Row { Text(stringResource(R.string.insights_week), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall); Text(stringResource(R.string.insights_look_back), style = MaterialTheme.typography.labelMedium) }
    Text((listOf(review.title) + review.sentences).map { it.text() }.joinToString(" "), style = MaterialTheme.typography.bodyMedium); Text(stringResource(R.string.insights_counted), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
} }
