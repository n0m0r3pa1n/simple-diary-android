package com.nmp90.mysimplediary.ask.impl.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.ask.api.ui.AskKey
import com.nmp90.mysimplediary.ask.impl.R
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.richtext.EntryLines
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.OnMood
import com.nmp90.mysimplediary.ui.SheetOver
import com.nmp90.mysimplediary.ui.StickyNotes
import com.nmp90.mysimplediary.ui.dayText
import com.nmp90.mysimplediary.ui.pastDayText
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

internal class AskActions(val onBack: () -> Unit = {}, val onAsk: (String) -> Unit = {}, val onAgain: () -> Unit = {}, val onTag: (String) -> Unit = {}, val onWhole: () -> Unit = {}, val onOpen: (Long) -> Unit = {}, val onKeep: (String) -> Unit = {}, val onOffer: () -> Unit = {})

@Composable internal fun AskRoute(key: AskKey, onBack: () -> Unit, onOpen: (Long) -> Unit, onOffer: () -> Unit, model: AskViewModel = assistedMetroViewModel<AskViewModel, AskViewModel.Factory> { create(key) }) {
    val state by model.state.collectAsStateWithLifecycle()
    // One who came with a question goes back to where it was asked.
    val back = { if (state.answer != null && key.question == null) model.leave() else onBack() }; BackHandler(state.answer != null) { back() }
    val actions = AskActions(back, model::ask, model::again, model::toggle, model::wholeDiary, onOpen, { model.keep(it, onOpen) }, onOffer)
    if (state.answer == null) AskScreen(state, actions) else AnswerScreen(state, actions)
}

@Composable internal fun AskScreen(state: AskState, actions: AskActions) = Room(state, actions, stringResource(R.string.ask_hint), Scene.Nook) { roomy ->
    Text(stringResource(if (state.hour in 4..11) R.string.ask_morning else if (state.hour in 12..17) R.string.ask_day else R.string.ask_evening), Modifier.padding(horizontal = 4.dp).semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
    val person = state.known.firstOrNull { it.startsWith("@") }?.drop(1); val tag = state.known.firstOrNull { it.startsWith("#") }
    val ideas = listOfNotNull(stringResource(R.string.ask_idea_week), stringResource(R.string.ask_idea_happy), tag?.let { stringResource(R.string.ask_idea_tag, it) }, person?.let { stringResource(R.string.ask_idea_person, it) })
    if (roomy) for (pair in ideas.withIndex().chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { for ((i, idea) in pair) Sticky(idea, i, Modifier.weight(1f), actions.onAsk); if (pair.size == 1) Box(Modifier.weight(1f)) } else for ((i, idea) in ideas.withIndex()) Sticky(idea, i, Modifier.fillMaxWidth(), actions.onAsk)
    if (state.offer) Surface(actions.onOffer, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) { Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon(DiaryIcons.Question, null, Modifier.size(18.dp)); Text(stringResource(R.string.ask_offer), style = MaterialTheme.typography.labelLarge) } }
}

/** A note on the wall with a question on it, a little crooked, as they are. */
@Composable private fun Sticky(text: String, i: Int, modifier: Modifier, onAsk: (String) -> Unit) = Surface({ onAsk(text) }, modifier.rotate(listOf(-1.4f, 1f, .8f, -1f)[i % 4]), shape = RoundedCornerShape(4.dp, 4.dp, 18.dp, 4.dp), color = StickyNotes[i % StickyNotes.size], contentColor = OnMood.first, shadowElevation = 3.dp) {
    Column(Modifier.heightIn(min = 96.dp).padding(16.dp, 10.dp, 16.dp, 14.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { Box(Modifier.size(9.dp).background(Diary.colors.moods[if (i % 2 == 0) 0 else 4], CircleShape)); Text(text, Modifier.fillMaxWidth(), style = EntryFont.Handwritten.text(17)) }
}

@Composable internal fun AnswerScreen(state: AskState, actions: AskActions) = state.answer?.let { a -> Room(state, actions, stringResource(R.string.ask_else), Scene.NookAnswer) { roomy ->
    Text(a.question, Modifier.padding(horizontal = 6.dp, vertical = 8.dp).then(if (roomy) Modifier.widthIn(max = 190.dp).heightIn(min = 76.dp) else Modifier).semantics { heading() }, style = EntryFont.Handwritten.text(20), maxLines = 6, overflow = TextOverflow.Ellipsis)
    Paper(state, a, actions)
    // The most fitting stands first, each under its day. The day has paper of its own, because the picture behind is dark in places.
    for ((day, entries) in a.entries.groupBy { it.day }) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) { Text(pastDayText(day, state.today), Modifier.padding(horizontal = 12.dp, vertical = 4.dp).semantics { heading() }, style = MaterialTheme.typography.labelMedium) }; EntryLines(entries, actions.onOpen, null) }
} } ?: Unit

@Composable private fun Paper(state: AskState, a: Answer, actions: AskActions) = Surface(Modifier.fillMaxWidth(), RoundedCornerShape(8.dp, 8.dp, 28.dp, 8.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 4.dp) { Column(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) {
    if (a.step == Step.Looking) return@Column Text(stringResource(R.string.ask_looking), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
    if (a.entries.isEmpty()) { Text(stringResource(R.string.ask_nothing), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineSmall); Text(stringResource(if (state.tags.isEmpty()) R.string.ask_nothing_about else R.string.ask_nothing_only), style = MaterialTheme.typography.bodyLarge); return@Column }
    val r = a.review; val first = a.entries.first()
    val (title, rest) = if (a.said != null) headline(a.said) else when (a.kind) { Kind.LastTime -> stringResource(R.string.ask_last, dayText(first.day, year = first.day.year != state.today.year)) to ""; Kind.Days -> if (r != null) r.title.text() to r.sentences.map { it.text() }.joinToString(" ") else pluralStringResource(R.plurals.ask_found, a.entries.size, a.entries.size) to ""; Kind.About -> stringResource(R.string.ask_close) to "" }
    // It is read aloud once it is whole, and not word by word.
    Column(if (a.step == Step.Writing) Modifier else Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(10.dp)) { Text(title, style = MaterialTheme.typography.headlineSmall); if (rest.isNotEmpty()) Text(rest, style = MaterialTheme.typography.bodyLarge) }
    if (r != null && r.period.span != com.nmp90.mysimplediary.insights.api.domain.Span.Day && r.marked > 1) Path(r)
    if (a.step == Step.Interrupted) { Text(stringResource(R.string.ask_interrupted), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium); TextButton(actions.onAgain, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ask_again)) } }
    Text(stringResource(if (a.said != null) R.string.ask_by_ai else R.string.ask_by_numbers), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    if (a.step == Step.Done && (a.said != null || r != null)) TextButton({ actions.onKeep("# ${a.question}\n" + listOf(title, rest).filter { it.isNotEmpty() }.joinToString(" ")) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.back_keep)) }
} }

/** The first sentence stands above the others. */
internal fun headline(text: String): Pair<String, String> { val end = Regex("[.!?](?=\\s)").find(text)?.range?.last; return if (end == null) text to "" else text.take(end + 1) to text.drop(end + 1).trim() }

/** The corner by the window, with the place to ask below and what is looked at above. */
@Composable private fun Room(state: AskState, actions: AskActions, hint: String, scene: Scene, content: @Composable (Boolean) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }; val roomy = LocalDensity.current.fontScale <= 1.3f
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        if (roomy) Corner(scene, Modifier.fillMaxSize(), alignment = if (scene == Scene.Nook) Alignment.BottomCenter else Alignment.TopCenter)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) { BackButton(actions.onBack) }
                if (scene == Scene.Nook || !roomy) Filter(state) { choosing = true }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(14.dp)) { content(roomy); if (scene != Scene.Nook && roomy) Filter(state) { choosing = true } }
            Field(hint, actions.onAsk)
        }
    }
    if (choosing) SheetOver({ choosing = false }) { TagsSheet(state.tags, state.known, actions.onTag, actions.onWhole) }
}

@Composable private fun Filter(state: AskState, onPress: () -> Unit) = Surface(onPress, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) { Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    Icon(DiaryIcons.Tag, null, Modifier.size(18.dp)); Text(if (state.tags.isEmpty()) stringResource(R.string.back_whole) else stringResource(R.string.ask_only, state.tags.joinToString(" ")), Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium); Icon(DiaryIcons.Down, null, Modifier.size(18.dp))
} }

@Composable private fun Field(hint: String, onAsk: (String) -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }; val keys = LocalFocusManager.current; val none = Color.Transparent; val send = stringResource(R.string.ask_send); fun ask() { if (typed.isNotBlank()) { keys.clearFocus(); onAsk(typed); typed = "" } }
    Surface(Modifier.fillMaxWidth().padding(12.dp), RoundedCornerShape(32.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 3.dp) { Row(Modifier.padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        TextField(typed, { typed = it.replace("\n", " ") }, Modifier.weight(1f).semantics { contentDescription = hint }, placeholder = { Text(hint) }, maxLines = 3, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { ask() }), colors = TextFieldDefaults.colors(focusedContainerColor = none, unfocusedContainerColor = none, focusedIndicatorColor = none, unfocusedIndicatorColor = none))
        Surface(::ask, Modifier.size(48.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primary) { Box(contentAlignment = Alignment.Center) { Icon(DiaryIcons.Send, send, Modifier.size(22.dp)) } }
    } }
}
