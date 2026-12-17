package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.compose.foundation.background
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.appearance.impl.R
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.BackdropImage
import com.nmp90.mysimplediary.richtext.BackdropPage
import com.nmp90.mysimplediary.ui.Tiles
import com.nmp90.mysimplediary.ui.ChoiceBar
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.ui.Badge
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.dayText
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Composable internal fun BackgroundRoute(note: Long, onBack: () -> Unit, onPlus: (Wanted) -> Unit, onPhoto: (String) -> Unit, name: String = rememberSaveable { Uuid.random().toHexString() }, model: EntryLookViewModel = assistedMetroViewModel<EntryLookViewModel, EntryLookViewModel.Factory> { create(note) }) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { BackgroundScreen(it, onBack, { onPlus(Wanted.Background) }, { if (it.plus) onPhoto(name) else onPlus(Wanted.OwnPhoto) }, remember(model, name) { model.ownPhotos(name) }) { b -> model.backdrop(b); onBack() } }
}

private enum class Kind(val title: Int, val group: Backdrop.Group?) { Color(R.string.background_color, null), Seasons(R.string.background_seasons, Backdrop.Group.Seasons), Animals(R.string.background_animals, Backdrop.Group.Animals), Nature(R.string.background_nature, Backdrop.Group.Nature) }

@Composable internal fun BackgroundScreen(state: EntryLook, onClose: () -> Unit, onPlus: () -> Unit, onOwn: () -> Unit = {}, own: Flow<String> = emptyFlow(), onApply: (Backdrop?) -> Unit) {
    var id by rememberSaveable { mutableStateOf(state.backdrop?.id) }; val chosen = remember(id) { Backdrop.of(id) }
    LaunchedEffect(own) { own.collect { id = it } }
    var kind by rememberSaveable { mutableStateOf(Kind.entries.first { it.group == (chosen as? Backdrop.Picture)?.group }) }
    val locked = state.locked(chosen); val name = stringResource(chosen.title)
    Column(Modifier.fillMaxSize().background(Diary.colors.room).statusBarsPadding()) {
        ChoosingBar(stringResource(R.string.background_title), locked, onClose, { onApply(chosen) }, onPlus)
        Box(Modifier.weight(.8f).fillMaxWidth().padding(bottom = 12.dp), Alignment.Center) { Preview(state, chosen) }
        Column(Modifier.weight(1f).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            ChoiceBar(Kind.entries, kind, { kind = it }) { stringResource(it.title) }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                if (kind == Kind.Color) Tiles(listOf<Backdrop?>(null) + Backdrop.colors, 4, gap = 2.dp) { b, m -> Tile(stringResource(b.title), b == chosen, state.locked(b), { id = b?.id }, m, 14.dp) { ColorTile(b) } }
                else Tiles(Backdrop.pictures.filter { it.group == kind.group }, 3, gap = 2.dp) { b, m -> Tile(stringResource(b.title), b == chosen, state.locked(b), { id = b.id }, m, 14.dp) { BackdropImage(b, Modifier.fillMaxWidth().aspectRatio(.9f), tiny = true) } }
            }
            Foot(stringResource(if (locked) R.string.background_try else if (chosen is Backdrop.Own) R.string.background_own_about else R.string.background_only_here, name), state.plus, onOwn)
        }
    }
}

@Composable private fun Foot(said: String, plus: Boolean, onOwn: () -> Unit) {
    val words: @Composable (Modifier) -> Unit = { Text(said, it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
    val own: @Composable () -> Unit = { Row(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onOwn).padding(horizontal = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Text(stringResource(R.string.background_own), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall); if (!plus) Badge(stringResource(R.string.look_plus)) } }
    if (LocalDensity.current.fontScale > 1.3f) Column(Modifier.padding(bottom = 8.dp).navigationBarsPadding()) { own(); words(Modifier) }
    else Row(Modifier.padding(start = 4.dp, top = 4.dp, bottom = 10.dp).navigationBarsPadding(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { words(Modifier.weight(1f)); own() }
}

@Composable private fun ColorTile(b: Backdrop?) = Box(Modifier.fillMaxWidth().height(72.dp).background(b?.paper ?: MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)).padding(8.dp), Alignment.BottomStart) {
    CompositionLocalProvider(LocalContentColor provides (b?.ink ?: MaterialTheme.colorScheme.onSurface)) { Text(stringResource(b.title), style = MaterialTheme.typography.labelSmall) }
}

/** The entry itself, small. A picture of a page, so its letters do not grow and it is not read aloud. */
@Composable private fun Preview(state: EntryLook, backdrop: Backdrop?) {
    val page: @Composable () -> Unit = { CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f)) { Column(Modifier.padding(14.dp), Arrangement.spacedBy(6.dp)) {
        state.sample.day?.let { Text(dayText(it), fontSize = 9.sp, lineHeight = 12.sp) }
        state.sample.title?.let { Text(it, style = state.font.heading(10), maxLines = 2, overflow = TextOverflow.Ellipsis) }
        Text(state.sample.text.ifEmpty { stringResource(R.string.look_preview_text1) }, style = state.font.text(10), maxLines = 12, overflow = TextOverflow.Ellipsis)
    } } }
    Box(Modifier.fillMaxHeight().aspectRatio(390f / 844f).clip(RoundedCornerShape(20.dp)).clearAndSetSemantics {}) {
        if (backdrop == null) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) { page() } else BackdropPage(backdrop, Modifier.fillMaxSize()) { page() }
    }
}

private val names = listOf(R.string.color_paper, R.string.color_sage, R.string.color_mint, R.string.color_sky, R.string.color_lavender, R.string.color_rose, R.string.color_peach, R.string.color_butter, R.string.color_sand, R.string.color_stone, R.string.color_dusk, R.string.color_forest,
    R.string.scene_orchard, R.string.scene_tulips, R.string.scene_sea, R.string.scene_sunflowers, R.string.scene_lake, R.string.scene_aurora, R.string.scene_fox, R.string.scene_cat, R.string.scene_whale, R.string.scene_owl, R.string.scene_penguins, R.string.scene_bunny, R.string.scene_mist, R.string.scene_lavender, R.string.scene_camp, R.string.scene_stones)
internal val Backdrop?.title: Int get() = if (this == null) R.string.background_none else if (this is Backdrop.Own) R.string.background_own else names[Backdrop.all.indexOf(this)]
