package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.appearance.impl.R
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.ui.Tiles
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.ui.Badge
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryRow
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable internal fun FontRoute(note: Long?, onBack: () -> Unit, onPlus: (Wanted) -> Unit, model: EntryLookViewModel = assistedMetroViewModel<EntryLookViewModel, EntryLookViewModel.Factory> { create(note) }) {
    val state by model.state.collectAsStateWithLifecycle()
    // Files of fonts are called many things by the apps that hold them, so every file can be chosen and is looked at afterwards.
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) model.addFont(it.toString()) }
    state?.let { FontScreen(it, note != null, onBack, { onPlus(Wanted.Font) }, { if (it.plus) choose.launch(arrayOf("*/*")) else onPlus(Wanted.OwnFont) }, model::removeFont, model.added) { f, size, all -> model.font(f, size, all); onBack() } }
}

/** For one entry ([ofEntry]) with a switch for those to come, or from the settings for those to come only. */
@Composable internal fun FontScreen(state: EntryLook, ofEntry: Boolean, onClose: () -> Unit, onPlus: () -> Unit, onAdd: () -> Unit = {}, onRemove: (EntryFont) -> Unit = {}, added: Flow<String> = emptyFlow(), onApply: (EntryFont, Int, Boolean) -> Unit) {
    var id by rememberSaveable { mutableStateOf(state.font.id) }; val font = state.fonts.firstOrNull { it.id == id } ?: EntryFont.of(id); LaunchedEffect(added) { added.collect { id = it } }
    var size by rememberSaveable { mutableIntStateOf(state.size) }; var all by rememberSaveable { mutableStateOf(false) }
    val paper = state.backdrop ?: Backdrop.of("color:peach")!!
    Column(Modifier.fillMaxSize().background(Diary.colors.room).statusBarsPadding()) {
        ChoosingBar(stringResource(R.string.font_title), state.locked(font), onClose, { onApply(font, size, all) }, onPlus)
        CompositionLocalProvider(LocalContentColor provides paper.ink) {
            Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().heightIn(max = 230.dp).background(paper.paper, RoundedCornerShape(24.dp)).verticalScroll(rememberScrollState()).padding(22.dp), Arrangement.spacedBy(8.dp)) {
                Text(state.sample.title ?: stringResource(R.string.look_preview_entry1), style = font.heading(size)); Text(stringResource(R.string.font_sample_latin), style = font.text(size)); Text(stringResource(R.string.font_sample_cyrillic), style = font.text(size))
            }
        }
        Column(Modifier.weight(1f).padding(top = 14.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
            Tiles(state.fonts, 2, gap = 4.dp) { f, m -> Tile(f.label, f == font, state.locked(f), { id = f.id }, m, 14.dp) { FontTile(f) } }
            state.told?.let { Text(stringResource(when (it) { FontTold.NoCyrillic -> R.string.font_no_cyrillic; FontTold.Damaged -> R.string.font_damaged; FontTold.NoSpace -> R.string.font_no_space }), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = if (it == FontTold.NoCyrillic) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            DiaryCard {
                SizeRow(size) { size = it }
                if (ofEntry) DiaryRow(stringResource(R.string.font_for_all), divided = true, checked = all, onChecked = { all = it })
                DiaryRow(stringResource(R.string.font_add), detail = stringResource(R.string.font_add_detail), divided = true, onClick = onAdd) { if (!state.plus) Badge(stringResource(R.string.look_plus)) }
                if (font.mine) DiaryRow(stringResource(R.string.font_remove, font.label), detail = stringResource(R.string.font_remove_detail), icon = DiaryIcons.Delete, divided = true, arrow = false, color = MaterialTheme.colorScheme.error, onClick = { id = EntryFont.Friendly.id; onRemove(font) })
            }
        }
    }
}

@Composable private fun FontTile(f: EntryFont) = Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).background(MaterialTheme.colorScheme.surfaceContainerLowest).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    Text(stringResource(R.string.font_letters), fontFamily = f.family, fontSize = (17 * f.scale).sp, maxLines = 1)
    Column { Text(f.label, style = MaterialTheme.typography.labelMedium); Text(stringResource(f.kind), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable private fun SizeRow(size: Int, onSize: (Int) -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 66.dp), verticalAlignment = Alignment.CenterVertically) {
    val now = pluralStringResource(R.plurals.font_size_now, size, size)
    Text(stringResource(R.string.font_size), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
    StepButton(stringResource(R.string.font_smaller), 15, size > EntryFont.SIZES.first) { onSize(size - 1) }
    Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 8.dp).semantics(mergeDescendants = true) { contentDescription = now }, Alignment.Center) { Text("$size", style = MaterialTheme.typography.titleSmall) }
    StepButton(stringResource(R.string.font_larger), 23, size < EntryFont.SIZES.last) { onSize(size + 1) }
}

@Composable private fun StepButton(name: String, letter: Int, enabled: Boolean, onClick: () -> Unit) = IconButton(onClick, Modifier.size(48.dp).semantics { contentDescription = name }, enabled) { Text(stringResource(R.string.font_step), fontSize = letter.sp, color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, style = MaterialTheme.typography.labelLarge.copy(fontSize = letter.sp)) }

private val EntryFont.kind get() = when (this) {
    EntryFont.Friendly -> R.string.font_friendly; EntryFont.Bookish -> R.string.font_bookish; EntryFont.Handwritten -> R.string.font_handwritten; EntryFont.Elegant -> R.string.font_elegant
    EntryFont.Round -> R.string.font_round; EntryFont.Playful -> R.string.font_playful; EntryFont.Script -> R.string.font_script; EntryFont.Typewriter -> R.string.font_typewriter; else -> R.string.font_yours
}
private val EntryFont.mine get() = id.startsWith("own:")
