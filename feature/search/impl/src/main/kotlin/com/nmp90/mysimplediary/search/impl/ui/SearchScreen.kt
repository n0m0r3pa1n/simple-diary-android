package com.nmp90.mysimplediary.search.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.FaceRow
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.notes.api.domain.NotesSearch
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.richtext.ShownFace
import com.nmp90.mysimplediary.search.impl.R
import com.nmp90.mysimplediary.search.impl.domain.Since
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.SectionTitle
import com.nmp90.mysimplediary.ui.dayText
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.datetime.LocalDate

internal class SearchWays(val onBack: () -> Unit = {}, val onChange: ((Wanted) -> Wanted) -> Unit = {}, val onOpen: (Long) -> Unit = {}, val onTag: (String) -> Unit = {}, val onForget: () -> Unit = {}, val onSearch: () -> Unit = {}, val onAsk: (String) -> Unit = {})

@Composable internal fun SearchRoute(today: () -> LocalDate, onBack: () -> Unit, onOpen: (Long) -> Unit, onTag: (String) -> Unit, onAsk: (String) -> Unit, model: SearchViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    SearchScreen(state, today(), SearchWays(onBack, model::change, { model.remember(); onOpen(it) }, onTag, model::forget, model::remember, { model.remember(); onAsk(it) }))
}

@Composable internal fun SearchScreen(state: SearchState, today: LocalDate, ways: SearchWays) {
    val w = state.wanted; val focus = remember { FocusRequester() }; val keys = LocalFocusManager.current; var came by rememberSaveable { mutableStateOf(false) }
    // The field is typed in here and only told of; what comes back later must not push the cursor.
    var typed by rememberSaveable { mutableStateOf(w.words) }
    fun look(words: String) { typed = words; ways.onChange { it.copy(words = words) } }
    LaunchedEffect(Unit) { if (!came) { came = true; focus.requestFocus() } }
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        if (LocalDensity.current.fontScale <= 1.3f) Corner(Scene.Shelf, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            val name = stringResource(R.string.search_hint); val none = Color.Transparent; val paper = MaterialTheme.colorScheme.surfaceContainerLowest
            TextField(typed, { look(it.replace("\n", " ")) }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).focusRequester(focus).semantics { contentDescription = name }, placeholder = { Text(name) }, leadingIcon = { BackButton(ways.onBack) },
                trailingIcon = if (typed.isEmpty()) null else ({ IconButton({ look(""); focus.requestFocus() }, Modifier.size(48.dp)) { Icon(DiaryIcons.Close, stringResource(R.string.search_clear), Modifier.size(20.dp)) } }), shape = RoundedCornerShape(28.dp), singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { ways.onSearch(); keys.clearFocus() }), colors = TextFieldDefaults.colors(focusedContainerColor = paper, unfocusedContainerColor = paper, focusedIndicatorColor = none, unfocusedIndicatorColor = none))
            if (w.nothing) Start(state, ways, ::look) else { Filters(state, ways); Found(state, today, ways) { keys.clearFocus(); ways.onOpen(it) } }
        }
    }
}

/** Before anything is typed: what was looked for last, faces, and the tags. */
@Composable private fun Start(state: SearchState, ways: SearchWays, look: (String) -> Unit) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
    if (state.recent.isNotEmpty()) { DiaryCard { state.recent.forEachIndexed { i, r -> DiaryRow(r, icon = DiaryIcons.Recent, divided = i > 0, onClick = { look(r) }, arrow = false) } }; TextButton(ways.onForget, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.search_forget)) } }
    state.asked?.let { t ->
        SectionTitle(if (t.id == com.nmp90.mysimplediary.tracking.api.domain.Trackers.FEELING) stringResource(R.string.search_felt) else t.name.text())
        DiaryCard { FaceRow(Character.of(t.character) ?: Character.Cat, t.tint, null, Modifier.padding(vertical = 8.dp)) { l -> ways.onChange { it.copy(level = l.number) } } }
    }
    if (state.tags.isNotEmpty()) { SectionTitle(stringResource(R.string.search_tags)); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { for (t in state.tags.take(40)) Surface({ ways.onTag(t) }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) { Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp), Alignment.Center) { Text(t, style = MaterialTheme.typography.labelMedium) } } } }
    Box(Modifier.size(150.dp))
}

@Composable private fun Filters(state: SearchState, ways: SearchWays) = Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
    val w = state.wanted; val since = mapOf(Since.Any to R.string.search_any_time, Since.Week to R.string.search_week, Since.Month to R.string.search_month, Since.Year to R.string.search_year)
    Choice(stringResource(since.getValue(w.since)), w.since != Since.Any, Since.entries.map { stringResource(since.getValue(it)) to { ways.onChange { x -> x.copy(since = it) } } })
    state.asked?.let { t -> val name = t.name.text(); val any = stringResource(R.string.search_any); Choice(stringResource(R.string.search_level, name, w.level?.let { stringResource(Level.of(it)!!.title).lowercase() } ?: any), w.level != null, listOf(any to { ways.onChange { it.copy(level = null) } }) + Level.entries.reversed().map { l -> stringResource(l.title) to { ways.onChange { it.copy(level = l.number) } } }) }
    val more = stringResource(R.string.search_tag); val left = state.tags.filter { it !in w.tags }.take(20)
    for (t in w.tags) Chip(t, true) { ways.onChange { it.copy(tags = it.tags - t) } }
    if (left.isNotEmpty()) Choice(more, false, left.map { t -> t to { ways.onChange { it.copy(tags = it.tags + t) } } })
    Chip(stringResource(R.string.search_photos), w.photos) { ways.onChange { it.copy(photos = !it.photos) } }
}

@Composable private fun Chip(name: String, on: Boolean, onPress: () -> Unit) = FilterChip(on, onPress, { Text(name, style = MaterialTheme.typography.labelMedium) }, shape = RoundedCornerShape(12.dp))
@Composable private fun Choice(name: String, on: Boolean, options: List<Pair<String, () -> Unit>>) = Box {
    var open by remember { mutableStateOf(false) }; Chip(name, on) { open = true }
    DropdownMenu(open, { open = false }) { for ((o, pick) in options) DropdownMenuItem({ Text(o) }, { open = false; pick() }) }
}

@Composable private fun Found(state: SearchState, today: LocalDate, ways: SearchWays, onOpen: (Long) -> Unit) {
    val hits = state.hits ?: return
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val meant = hits.isEmpty() && state.near.isNotEmpty()
        if (meant) item("meant") { Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) { Text(stringResource(R.string.search_like_it), style = MaterialTheme.typography.headlineSmall); Text(stringResource(R.string.search_no_words), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) } }
        else item("count") { Text(if (hits.isEmpty()) stringResource(R.string.search_nothing) else if (hits.size >= NotesSearch.LIMIT) stringResource(R.string.search_many, NotesSearch.LIMIT) else pluralStringResource(R.plurals.search_found, hits.size, hits.size), Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium) }
        if (hits.isEmpty() && !meant) item("else") { TextButton({ ways.onChange { Wanted(it.words) } }, Modifier.heightIn(min = 48.dp), enabled = state.wanted != Wanted(state.wanted.words)) { Text(stringResource(R.string.search_without_filters)) } }
        items(hits, { it.id }) { Found(it, today, onOpen) }
        if (hits.isNotEmpty() && state.near.isNotEmpty()) item("near") { SectionTitle(stringResource(R.string.search_near)) }
        items(state.near, { "near ${it.id}" }) { Found(it, today, onOpen) }
        // One word is looked for; a few words may be a question.
        val words = state.wanted.words.trim(); if (' ' in words) item("ask") { Surface({ ways.onAsk(words) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.tertiaryContainer) { Row(Modifier.padding(horizontal = 18.dp, vertical = 13.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(stringResource(R.string.search_ask), style = MaterialTheme.typography.titleSmall); Text(words, style = MaterialTheme.typography.bodyMedium) }; Icon(DiaryIcons.Next, null, Modifier.size(20.dp)) } } }
    }
}

@Composable private fun Found(h: Hit, today: LocalDate, onOpen: (Long) -> Unit) = Surface(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) { Column(Modifier.clickable(role = Role.Button) { onOpen(h.id) }.padding(horizontal = 18.dp, vertical = 13.dp), Arrangement.spacedBy(4.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { h.shown?.let { ShownFace(it, 28, alone = true) }; Text(dayText(h.day, year = h.day.year != today.year), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
    h.title?.let { Text(marked(it, h.titleMarks), style = MaterialTheme.typography.titleSmall) }
    if (h.snippet.isNotEmpty()) Text(marked(h.snippet, h.marks), style = EntryFont.Friendly.text(15))
} }

@Composable private fun marked(text: String, marks: List<IntRange>): AnnotatedString { val style = SpanStyle(background = MaterialTheme.colorScheme.secondaryContainer, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.SemiBold); return remember(text, marks, style) { AnnotatedString(text, marks.map { AnnotatedString.Range(style, it.first, it.last + 1) }) } }
