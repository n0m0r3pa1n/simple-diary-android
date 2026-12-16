package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.appearance.impl.R
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.HouseAt
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.ChoiceBar
import com.nmp90.mysimplediary.ui.ChoiceDot
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryLook
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.DiaryTheme
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.Palette
import com.nmp90.mysimplediary.ui.canMatchWallpaper
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable internal fun LookRoute(first: Boolean, onBack: () -> Unit, onPlace: () -> Unit, model: LookViewModel = metroViewModel()) {
    val look by model.look.collectAsStateWithLifecycle(); val place by model.place.collectAsStateWithLifecycle()
    look?.let { LookScreen(it, place, first, canMatchWallpaper(), LookActions(model::palette, model::mode, model::wallpaper, model::finish, onBack, onPlace)) }
}

internal class LookActions(val onPalette: (LookPalette) -> Unit = {}, val onMode: (LookMode) -> Unit = {}, val onWallpaper: (Boolean) -> Unit = {}, val onContinue: () -> Unit = {}, val onBack: () -> Unit = {}, val onPlace: () -> Unit = {})

@Composable internal fun LookScreen(look: Look, place: Place, first: Boolean, wallpaperPossible: Boolean, actions: LookActions) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow).statusBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(16.dp)) {
            Column(Modifier.padding(top = if (first) 36.dp else 8.dp, bottom = 6.dp), Arrangement.spacedBy(6.dp)) {
                if (!first) BackButton(actions.onBack, Modifier.padding(start = 0.dp))
                Text(stringResource(R.string.look_title), Modifier.padding(horizontal = 4.dp).semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
                if (first) Text(stringResource(R.string.look_later), Modifier.padding(horizontal = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
            }
            Row(Modifier.selectableGroup(), Arrangement.spacedBy(14.dp)) { for (p in LookPalette.entries) PaletteChoice(p, look, place, { actions.onPalette(p) }, Modifier.weight(1f)) }
            ChoiceBar(LookMode.entries, look.mode, actions.onMode) { stringResource(it.title) }
            if (wallpaperPossible) DiaryCard { DiaryRow(stringResource(R.string.look_wallpaper), detail = stringResource(R.string.look_wallpaper_detail), checked = look.wallpaper, onChecked = actions.onWallpaper) }
            DiaryCard(Modifier.padding(bottom = 16.dp)) { DiaryRow(stringResource(R.string.look_place), detail = stringResource(place.title), onClick = actions.onPlace) }
        }
        if (first) MainButton(stringResource(R.string.look_continue), actions.onContinue, Modifier.padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 28.dp).navigationBarsPadding())
    }
}

@Composable private fun PaletteChoice(palette: LookPalette, look: Look, place: Place, onPick: () -> Unit, modifier: Modifier) {
    val on = look.palette == palette && !look.wallpaper; val shape = RoundedCornerShape(24.dp)
    Column(modifier.clip(shape).selectable(on, role = Role.RadioButton, onClick = onPick), Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().height(330.dp).border(if (on) 3.dp else 1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape).clip(shape).alpha(if (look.wallpaper) .45f else 1f).clearAndSetSemantics {}) { Preview(palette, look.mode, place) }
        Row(Modifier.padding(start = 4.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { ChoiceDot(on); Text(stringResource(palette.title), style = MaterialTheme.typography.titleMedium) }
    }
}

/** A small journal in this palette. Its letters stay small, because it is a picture and the name below it says the same. */
@Composable private fun Preview(palette: LookPalette, mode: LookMode, place: Place) {
    val dark = when (mode) { LookMode.Dark -> true; LookMode.Light -> false; LookMode.System -> isSystemInDarkTheme() }
    DiaryTheme(DiaryLook(if (palette == LookPalette.Rose) Palette.Rose else Palette.Sage, dark)) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f)) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                HouseAt(place, Modifier.fillMaxSize())
                Column(Modifier.padding(12.dp), Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.look_preview_day), Modifier.padding(top = 6.dp, bottom = 24.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall)
                    Small { Text(stringResource(R.string.look_preview_prompt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface); Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(8.dp)) { for (c in listOf(Character.SleepyDog, Character.Bowl, Character.Cat)) Face(c, Level.Good, size = 30.dp) } }
                    Small { Entry(R.string.look_preview_entry1, R.string.look_preview_text1) }
                    Small { Entry(R.string.look_preview_entry2, R.string.look_preview_text2) }
                }
            }
        }
    }
}

@Composable private fun Small(content: @Composable () -> Unit) = Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(12.dp)).padding(10.dp)) { content() }
@Composable private fun Entry(title: Int, text: Int) { Text(stringResource(title), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface); Text(stringResource(text), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }

internal val LookPalette.title get() = when (this) { LookPalette.Sage -> R.string.look_sage; LookPalette.Rose -> R.string.look_rose }
internal val LookMode.title get() = when (this) { LookMode.System -> R.string.look_system; LookMode.Light -> R.string.look_light; LookMode.Dark -> R.string.look_dark }
