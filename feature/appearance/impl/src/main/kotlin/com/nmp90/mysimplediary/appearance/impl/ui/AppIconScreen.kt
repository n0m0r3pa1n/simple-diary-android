package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.appearance.impl.R
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcon
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcons
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.Tiles
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The icon that is there now is never locked, so one chosen with Plus stays when Plus ends. */
data class AppIconState(val now: AppIcon, val plus: Boolean) { fun locked(icon: AppIcon) = !plus && icon != AppIcon.House && icon != now }

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class AppIconViewModel(private val icons: AppIcons, plus: Plus) : ViewModel() {
    val state: StateFlow<AppIconState?> = combine(icons.now, plus.active, ::AppIconState).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun use(icon: AppIcon) { viewModelScope.launch { icons.use(icon) } }
}

@Composable internal fun AppIconRoute(onBack: () -> Unit, onPlus: () -> Unit, model: AppIconViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { AppIconScreen(it, onBack, onPlus) { icon -> if (icon != it.now) model.use(icon); onBack() } }
}

@Composable internal fun AppIconScreen(state: AppIconState, onBack: () -> Unit, onPlus: () -> Unit, onUse: (AppIcon) -> Unit) {
    var icon by rememberSaveable { mutableStateOf(state.now) }; val locked = state.locked(icon)
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(stringResource(R.string.icon_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }
            Box(Modifier.weight(1f)) {
                if (LocalDensity.current.fontScale <= 1.3f) Corner(Scene.Icons, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.icon_about), Modifier.padding(start = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                    Tiles(AppIcon.entries, 3, gap = 12.dp) { i, m ->
                        Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
                            // The phone cuts about a third of an icon away for its own shape; here it is cut the same.
                            Tile(stringResource(i.title), i == icon, state.locked(i), { icon = i }, Modifier.size(102.dp), 26.dp) { Image(painterResource(i.whole), null, Modifier.fillMaxSize().scale(1.5f)) }
                            Text(stringResource(i.title), Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                        }
                    }
                    Box(Modifier.size(90.dp))
                }
            }
            MainButton(stringResource(if (locked) R.string.icon_use_plus else if (icon == state.now) R.string.icon_keep else R.string.icon_use), { if (locked) onPlus() else onUse(icon) }, Modifier.padding(16.dp).navigationBarsPadding())
        }
    }
}

internal val AppIcon.title get() = when (this) { AppIcon.House -> R.string.icon_house; AppIcon.Night -> R.string.icon_night; AppIcon.Winter -> R.string.icon_winter; AppIcon.Cat -> R.string.icon_cat; AppIcon.Dog -> R.string.icon_dog; AppIcon.Cloud -> R.string.icon_cloud; AppIcon.Sun -> R.string.icon_sun; AppIcon.Heart -> R.string.icon_heart; AppIcon.Plain -> R.string.icon_plain }
private val AppIcon.whole get() = when (this) { AppIcon.House -> R.drawable.icon_house_whole; AppIcon.Night -> R.drawable.icon_night_whole; AppIcon.Winter -> R.drawable.icon_winter_whole; AppIcon.Cat -> R.drawable.icon_cat_whole; AppIcon.Dog -> R.drawable.icon_dog_whole; AppIcon.Cloud -> R.drawable.icon_cloud_whole; AppIcon.Sun -> R.drawable.icon_sun_whole; AppIcon.Heart -> R.drawable.icon_heart_whole; AppIcon.Plain -> R.drawable.icon_plain_whole }
