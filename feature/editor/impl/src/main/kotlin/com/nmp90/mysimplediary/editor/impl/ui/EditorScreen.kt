package com.nmp90.mysimplediary.editor.impl.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import com.nmp90.mysimplediary.editor.impl.domain.Asked
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.FaceRow
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.editor.impl.R
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.markdown.Markdown.Block
import com.nmp90.mysimplediary.markdown.Markdown.Mark
import com.nmp90.mysimplediary.navigation.Notice
import com.nmp90.mysimplediary.navigation.Notices
import com.nmp90.mysimplediary.richtext.BackdropImage
import com.nmp90.mysimplediary.richtext.CALM
import com.nmp90.mysimplediary.richtext.Inks
import com.nmp90.mysimplediary.richtext.paperUnder
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.SheetOver
import com.nmp90.mysimplediary.ui.StatusBarOver
import com.nmp90.mysimplediary.ui.shortDayText
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.LocalDate
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Everything a person can do here besides writing. */
internal class EditorActions(
    val text: () -> String = { "" }, val onText: (String) -> Unit = {}, val onBack: () -> Unit = {}, val onSave: () -> Unit = {}, val onDay: (LocalDate) -> Unit = {}, val onTag: (String) -> Unit = {}, val onNewTag: (String) -> Boolean = { true }, val onAnother: () -> Unit = {}, val onFeel: (Int) -> Unit = {},
    val onBackground: () -> Unit = {}, val onFont: () -> Unit = {}, val onPin: () -> Unit = {}, val onShare: () -> Unit = {}, val onDelete: () -> Unit = {},
    val onAddPhoto: () -> Unit = {}, val photo: (String) -> String? = { null }, val chosen: Flow<String> = emptyFlow(), val onVersions: () -> Unit = {}, val onPlusTemplates: () -> Unit = {}, val onTell: () -> Unit = {}, val outside: Flow<String> = emptyFlow(),
)

@OptIn(ExperimentalUuidApi::class)
@Composable internal fun EditorRoute(
    key: EditorKey, notices: Notices, onBack: () -> Unit, onBackground: (Long) -> Unit, onFont: (Long) -> Unit, onPhoto: (String) -> Unit, onMorePhotos: () -> Unit, onVersions: (Long) -> Unit, onPlusTemplates: () -> Unit, onTell: (Long) -> Unit, name: String = rememberSaveable { Uuid.random().toHexString() },
    model: EditorViewModel = assistedMetroViewModel<EditorViewModel, EditorViewModel.Factory> { create(key, name) },
) {
    val state by model.state.collectAsStateWithLifecycle(); val missing by model.missing.collectAsStateWithLifecycle(); val context = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { model.flush() }
    LaunchedEffect(missing) { if (missing) onBack() }
    BackHandler(state?.stuck == true) { model.finish(onBack) }
    val actions = remember(model, notices, context) {
        EditorActions(model::text, model::type, { model.finish(onBack) }, { model.finish(onBack) }, model::moveTo, model::toggle, model::add, model::anotherQuestion, model::feel, { model.withEntry(onBackground) }, { model.withEntry(onFont) },
            { model.pin { kept -> if (!kept) notices.show(Notice(Words.Res(R.string.editor_three_pinned))) } }, { context.share(Markdown.readable(model.text)) },
            { model.delete { undo -> onBack(); notices.show(Notice(Words.Res(R.string.editor_deleted), Words.Res(R.string.editor_undo), undo)) } }, { model.addPhoto(onPhoto, onMorePhotos) }, model::photo, model.chosen, { model.withEntry(onVersions) }, onPlusTemplates, { model.withEntry(onTell) }, model.outside)
    }
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) { state?.let { EditorScreen(it, actions) } }
}

private fun Context.share(text: String) = startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))

private enum class Over { Tags, Entry, Day, Photo, Templates }

@Composable internal fun EditorScreen(state: EditorState, actions: EditorActions, pen: Pen = rememberPen()) {
    var over by rememberSaveable { mutableStateOf<Over?>(null) }; var source by rememberSaveable { mutableStateOf(false) }; var feeling by rememberSaveable { mutableStateOf(false) }; val focus = LocalFocusManager.current
    val open: (Over) -> Unit = { focus.clearFocus(); over = it }
    var pressed by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(actions, pen) { actions.outside.collect(pen::follow) }
    LaunchedEffect(actions, pen) { actions.chosen.collect { id -> while (pen.field == null) withFrameNanos {}; pen.photo(id) } }
    val backdrop = state.backdrop; val inks = Inks.on(backdrop)
    if (backdrop != null) StatusBarOver(backdrop.dark)
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        // The backdrop does not move when the keyboard comes.
        if (backdrop != null) BackdropImage(backdrop, Modifier.fillMaxSize(), focus = 1f)
        CompositionLocalProvider(LocalContentColor provides inks.text) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                TopBar(state, source, { source = it }, { open(Over.Day) }, { open(Over.Entry) }, actions)
                Tags(state, inks, feeling, { feeling = !feeling }) { open(Over.Tags) }
                val tracker = state.tracker
                if (feeling && tracker != null) Surface(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), RoundedCornerShape(22.dp), MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.colorScheme.onSurface) {
                    FaceRow(Character.of(tracker.character) ?: Character.Cat, tracker.tint, state.level?.let(Level::of), Modifier.padding(8.dp)) { actions.onFeel(it.number); feeling = false }
                }
                if (state.stuck) Text(stringResource(R.string.editor_stuck), Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.error).padding(horizontal = 20.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.onError, style = MaterialTheme.typography.bodyMedium)
                Words(state, source, actions, pen, inks, Modifier.weight(1f), { open(Over.Templates) }) { pressed = it; open(Over.Photo) }
                Tools(pen, actions.onAddPhoto, actions.onTell)
            }
        }
    }
    val close = { over = null }
    if (over != null) SheetOver(close) { when (over) {
        Over.Tags -> TagsSheet(state.tags, state.inText, state.known, actions.onTag, actions.onNewTag, close)
        Over.Entry -> EntrySheet(state.nothing, state.pinned, { close(); actions.onBackground() }, { close(); actions.onFont() }, { close(); actions.onPin() }, { close(); actions.onVersions() }, { close(); actions.onShare() }, { close(); actions.onDelete() })
        Over.Day -> DaySheet(state.day, state.today, state.time, actions.onDay, close)
        Over.Photo -> PhotoSheet(pen.caption(pressed).orEmpty(), { pen.caption(pressed, it); close() }, { pen.withoutPhoto(pressed); close() })
        Over.Templates -> TemplatesSheet(state.templates, state.plus) { t -> close(); if (state.plus || t in state.templates) pen.begin(t) else actions.onPlusTemplates() }
        null -> Unit
    } }
}

/** With large letters the day stands in a row of its own, so that it is not broken. */
@Composable private fun TopBar(state: EditorState, source: Boolean, onSource: (Boolean) -> Unit, onDay: () -> Unit, onMore: () -> Unit, actions: EditorActions) {
    val tall = LocalDensity.current.fontScale > 1.3f
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(actions.onBack)
            Box(Modifier.weight(1f)) { if (!tall) Day(state, onDay) }
            val name = stringResource(R.string.editor_show_source)
            Box(Modifier.size(48.dp).clip(CircleShape).background(if (source) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).toggleable(source, role = Role.Switch, onValueChange = onSource).semantics { contentDescription = name }, Alignment.Center) {
                Text(stringResource(R.string.editor_m), color = if (source) MaterialTheme.colorScheme.onPrimaryContainer else LocalContentColor.current, style = MaterialTheme.typography.labelMedium, softWrap = false)
            }
            IconButton(onMore, Modifier.size(48.dp)) { Icon(DiaryIcons.More, stringResource(R.string.editor_more)) }
            Button(actions.onSave, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.editor_save), style = MaterialTheme.typography.labelMedium) }
        }
        if (tall) Box(Modifier.padding(horizontal = 14.dp)) { Day(state, onDay) }
    }
}

@Composable private fun Day(state: EditorState, onDay: () -> Unit) = Row(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = stringResource(R.string.editor_change_day), role = Role.Button, onClick = onDay).padding(horizontal = 4.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
    Text(shortDayText(state.day, state.today), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall); Icon(DiaryIcons.Down, null, Modifier.size(18.dp))
}

@Composable private fun Tags(state: EditorState, inks: Inks, feeling: Boolean, onFeeling: () -> Unit, onOpen: () -> Unit) = Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
    val tracker = state.tracker; val level = state.level?.let(Level::of)
    if (tracker != null) {
        val ask = stringResource(R.string.editor_how); val name = tracker.name.text(); val said = if (level == null) ask else if (tracker.id == Trackers.FEELING) stringResource(level.title) else stringResource(R.string.editor_marked, name, stringResource(level.title).lowercase())
        Surface(onFeeling, Modifier.padding(start = 2.dp, end = 6.dp).heightIn(min = 48.dp).semantics { contentDescription = if (level == null) ask else "$name: $said"; if (feeling) collapse { onFeeling(); true } else expand { onFeeling(); true } }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest, contentColor = MaterialTheme.colorScheme.onSurface) {
            Row(Modifier.padding(start = 6.dp, end = 14.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { Face(Character.of(tracker.character) ?: Character.Cat, level ?: Level.Good, tint = tracker.tint, size = 34.dp); Text(said, style = MaterialTheme.typography.labelMedium) }
        }
    }
    for (t in state.tags) Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 4.dp), Alignment.Center) {
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) { Text(t, Modifier.padding(horizontal = 11.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium) }
    }
    val add = stringResource(R.string.editor_add_tag)
    Row(Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onOpen).semantics(mergeDescendants = true) { contentDescription = add }.padding(horizontal = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Icon(DiaryIcons.Plus, null, Modifier.size(20.dp), inks.quiet); if (state.tags.isEmpty()) Text(stringResource(R.string.editor_tags), color = inks.quiet, style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Words(state: EditorState, source: Boolean, actions: EditorActions, pen: Pen, inks: Inks, modifier: Modifier, onTemplates: () -> Unit, onPhoto: (Int) -> Unit) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val room = constraints.maxHeight; val ask = state.blank && state.question != null
    if (state.backdrop == null && !WindowInsets.isImeVisible && pen.height < room * .6f && LocalDensity.current.fontScale <= 1.3f) Corner(Scene.Desk, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
    Column(Modifier.fillMaxSize().padding(top = 6.dp)) {
        val field = if (ask) Modifier.heightIn(min = 56.dp) else Modifier.weight(1f)
        val paper = when {
            source -> Modifier.padding(horizontal = 12.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(top = 12.dp)
            ask -> Modifier.padding(horizontal = 12.dp).border(2.dp, inks.accent, RoundedCornerShape(18.dp)).padding(top = 12.dp)
            else -> Modifier.paperUnder(state.backdrop, pen.height > room * CALM)
        }
        WordsField(actions.text, actions.onText, pen, state.font, state.size, if (source) Inks.on(null) else inks, source, state.fresh, Modifier.fillMaxWidth().then(field).then(paper), actions.photo, onPhoto)
        if (ask) Question(state.question, { pen.answer(it) }, actions.onAnother)
        // Only on a new page. One that was emptied on purpose is left alone.
        if (state.blank && state.fresh && !source) TextButton(onTemplates, Modifier.padding(horizontal = 12.dp).heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = inks.accent)) { Text(stringResource(R.string.starters_begin)) }
    }
}

@Composable private fun Question(asked: Asked, onAnswer: (String) -> Unit, onAnother: () -> Unit) {
    val question = asked.of(stringArrayResource(R.array.editor_questions).toList())
    Surface(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), RoundedCornerShape(22.dp), MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).clickable(role = Role.Button) { onAnswer(question) }.heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 12.dp), Alignment.CenterStart) { Text(question, style = MaterialTheme.typography.titleSmall) }
            IconButton(onAnother, Modifier.padding(end = 8.dp).size(48.dp)) { Icon(DiaryIcons.Another, stringResource(R.string.editor_another)) }
        }
    }
}

@Composable private fun Tools(pen: Pen, onPhoto: () -> Unit, onTell: () -> Unit) = Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer, contentColor = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.navigationBarsPadding().imePadding().heightIn(min = 60.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
        @Composable fun block(icon: ImageVector, name: Int, block: Block) = Tool(icon, stringResource(name), pen.shape.block == block) { pen.block(block) }
        @Composable fun mark(icon: ImageVector, name: Int, mark: Mark) = Tool(icon, stringResource(name), mark in pen.shape.marks) { pen.mark(mark) }
        IconButton(onPhoto, Modifier.size(48.dp)) { Icon(DiaryIcons.Picture, stringResource(R.string.editor_photo), Modifier.size(23.dp)) }
        IconButton(onTell, Modifier.size(48.dp)) { Icon(DiaryIcons.Microphone, stringResource(R.string.editor_tell), Modifier.size(23.dp)) }
        block(DiaryIcons.Bullets, R.string.editor_bullets, Block.Bullet); block(DiaryIcons.Checks, R.string.editor_checks, Block.Check); block(DiaryIcons.Heading, R.string.editor_heading, Block.Heading)
        mark(DiaryIcons.Bold, R.string.editor_bold, Mark.Bold); mark(DiaryIcons.Italic, R.string.editor_italic, Mark.Italic)
        block(DiaryIcons.Numbers, R.string.editor_numbers, Block.Number); block(DiaryIcons.Quote, R.string.editor_quote, Block.Quote)
    }
}

@Composable private fun Tool(icon: ImageVector, name: String, on: Boolean, onPress: () -> Unit) = Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).toggleable(on, role = Role.Checkbox) { onPress() }.semantics { contentDescription = name }, Alignment.Center) {
    Icon(icon, null, Modifier.size(23.dp), if (on) MaterialTheme.colorScheme.onPrimaryContainer else LocalContentColor.current)
}
