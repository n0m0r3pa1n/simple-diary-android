package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.appearance.impl.R
import com.nmp90.mysimplediary.art.HouseAt
import com.nmp90.mysimplediary.art.HouseView
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.ui.Tiles
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.SectionTitle
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable internal fun PlaceRoute(onBack: () -> Unit, onPlus: () -> Unit, model: PlaceViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { PlaceScreen(it, onBack, onPlus) { place -> model.move(place); onBack() } }
}

@Composable internal fun PlaceScreen(state: PlaceState, onBack: () -> Unit, onPlus: () -> Unit, onMove: (Place) -> Unit) {
    var place by rememberSaveable { mutableStateOf(state.home) }; var night by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val look = Diary.look; val dark = night ?: look.dark; val locked = state.locked(place)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box {
                HouseAt(place, Modifier.fillMaxWidth().aspectRatio(350f / 236f), look.copy(dark = dark), HouseView.Near, description = stringResource(place.title))
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), Arrangement.SpaceBetween) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) { BackButton(onBack) }
                    Surface({ night = !dark }, Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) { Box(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), Alignment.Center) { Text(stringResource(if (dark) R.string.place_by_day else R.string.place_at_night), style = MaterialTheme.typography.labelMedium) } }
                }
            }
            Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.place_title), Modifier.padding(start = 4.dp, top = 16.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.place_stays), Modifier.padding(start = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                for ((title, places) in listOf(R.string.place_any_time to Place.entries.take(4), R.string.place_seasons to Place.entries.drop(4))) {
                    SectionTitle(stringResource(title))
                    Tiles(places, 4, gap = 4.dp) { p, m ->
                        Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
                            Tile(stringResource(p.title), p == place, state.locked(p), { place = p }, Modifier.fillMaxWidth(), 20.dp) { HouseAt(p, Modifier.fillMaxWidth().aspectRatio(1f), look.copy(dark = dark), HouseView.Close) }
                            Text(stringResource(p.title), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                        }
                    }
                }
                Box(Modifier.size(8.dp))
            }
        }
        MainButton(stringResource(if (locked) R.string.place_live_plus else R.string.place_live), { if (locked) onPlus() else onMove(place) }, Modifier.padding(16.dp).navigationBarsPadding())
    }
}

internal val Place.title get() = when (this) {
    Place.Hills -> R.string.place_hills; Place.Sea -> R.string.place_sea; Place.Lake -> R.string.place_lake; Place.City -> R.string.place_city
    Place.Spring -> R.string.place_spring; Place.Summer -> R.string.place_summer; Place.Autumn -> R.string.place_autumn; Place.Winter -> R.string.place_winter
}
