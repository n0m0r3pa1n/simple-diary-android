package com.nmp90.mysimplediary.tracking.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.FaceRow
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.art.TINTS
import com.nmp90.mysimplediary.art.tintColor
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.tracking.api.ui.OwnTrackerKey
import com.nmp90.mysimplediary.tracking.impl.R
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.SectionTitle
import com.nmp90.mysimplediary.ui.Tiles
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@Composable internal fun OwnTrackerRoute(key: OwnTrackerKey, onBack: () -> Unit, onMade: () -> Unit, model: OwnTrackerViewModel = assistedMetroViewModel<OwnTrackerViewModel, OwnTrackerViewModel.Factory> { create(key) }) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { OwnTrackerScreen(it, onBack) { name, character, tint -> model.make(name, character.id, tint, onMade) } }
}

@Composable internal fun OwnTrackerScreen(state: OwnState, onBack: () -> Unit, onMake: (String, Character, Int) -> Unit) {
    val old = state.old; var name by rememberSaveable { mutableStateOf(old?.name?.let { (it as? com.nmp90.mysimplediary.base.Words.Plain)?.text }.orEmpty()) }
    var character by rememberSaveable { mutableStateOf(old?.let(::characterOf) ?: Character.Sun) }; var tint by rememberSaveable { mutableIntStateOf(old?.tint ?: 0) }
    val clean = name.trim(); val taken = state.taken.map { it.text() }.any { it.equals(clean, ignoreCase = true) }
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        if (LocalDensity.current.fontScale <= 1.3f) Corner(Scene.TrackingNew, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            TitleBar(stringResource(if (old == null) R.string.own_title else R.string.own_change), onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(14.dp)) {
                DiaryCard {
                    val ask = stringResource(R.string.own_name); val big = EntryFont.Friendly.text(24).copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(ask, Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    val none = Color.Transparent
                    TextField(name, { name = it.replace("\n", "").take(Trackers.LONGEST_NAME) }, Modifier.fillMaxWidth().offset(x = (-16).dp).semantics { contentDescription = ask }, textStyle = big, singleLine = true, placeholder = { Text(stringResource(R.string.own_hint), style = EntryFont.Friendly.text(20)) },
                        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), colors = TextFieldDefaults.colors(focusedContainerColor = none, unfocusedContainerColor = none, unfocusedIndicatorColor = none))
                    if (taken) Text(stringResource(R.string.own_taken), Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                val faces = stringResource(R.string.own_faces); DiaryCard { FaceRow(character, tint, null, Modifier.padding(vertical = 10.dp).semantics { contentDescription = faces }) }
                SectionTitle(stringResource(R.string.own_character))
                Tiles(Character.entries, 5, gap = 8.dp) { c, m -> PickCharacter(c, tint, c == character, m) { character = c; tint = 0 } }
                SectionTitle(stringResource(R.string.own_tint))
                Tiles((0 until TINTS).toList(), 5, gap = 8.dp) { t, m -> PickColor(stringResource(R.string.own_tint_name, t + 1), t == tint, m, tintColor(character, t)) { tint = t } }
                Box(Modifier.size(8.dp))
            }
            MainButton(when { clean.isEmpty() -> stringResource(R.string.own_no_name); old != null -> stringResource(R.string.own_save); else -> stringResource(R.string.own_start, clean) }, { onMake(clean, character, tint) }, Modifier.padding(16.dp).navigationBarsPadding(), enabled = clean.isNotEmpty() && !taken)
        }
    }
}

@Composable private fun tile(on: Boolean, modifier: Modifier, name: String, height: Int, onPick: () -> Unit) = RoundedCornerShape(20.dp).let { shape -> modifier.height(height.dp).clip(shape).background(if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest)
    .then(if (on) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier).selectable(on, role = Role.RadioButton, onClick = onPick).semantics { contentDescription = name } }
@Composable private fun PickCharacter(c: Character, tint: Int, on: Boolean, modifier: Modifier, onPick: () -> Unit) = Box(tile(on, modifier, stringResource(c.title), 64, onPick), Alignment.Center) { Face(c, Level.Good, tint = if (on) tint else 0, size = 50.dp) }
@Composable private fun PickColor(name: String, on: Boolean, modifier: Modifier, color: Color, onPick: () -> Unit) = Box(tile(on, modifier, name, 56, onPick), Alignment.Center) { Box(Modifier.size(30.dp).background(color, CircleShape)) }

private val Character.title get() = when (this) {
    Character.Cat -> R.string.character_cat; Character.SleepyDog -> R.string.character_sleepy; Character.Bowl -> R.string.character_bowl; Character.Sun -> R.string.character_sun; Character.Butterfly -> R.string.character_butterfly
    Character.Cloud -> R.string.character_cloud; Character.Drop -> R.string.character_drop; Character.FlowerPot -> R.string.character_pot; Character.Heart -> R.string.character_heart; Character.Dog -> R.string.character_dog
}
