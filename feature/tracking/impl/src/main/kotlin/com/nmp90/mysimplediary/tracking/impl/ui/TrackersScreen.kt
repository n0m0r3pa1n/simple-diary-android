package com.nmp90.mysimplediary.tracking.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.impl.R
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.SectionTitle
import com.nmp90.mysimplediary.ui.Tiles
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.math.roundToInt

@Composable internal fun TrackersRoute(onBack: () -> Unit, onOwn: (String?) -> Unit, model: TrackersViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { TrackersScreen(it, onBack, onOwn, model::start, model::stop, model::move) }
}

@Composable internal fun TrackersScreen(state: TrackersState, onBack: () -> Unit, onOwn: (String?) -> Unit, onStart: (String) -> Unit, onStop: (String) -> Unit, onMove: (String, Int) -> Unit) {
    // Pressing what cannot be added now turns the note into an answer.
    var asked by rememberSaveable { mutableStateOf(false) }; val refused = state.full && asked
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        if (LocalDensity.current.fontScale <= 1.3f) Corner(Scene.Tracking, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TitleBar(stringResource(R.string.track_title), onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
                if (state.mine.isNotEmpty()) DiaryCard { state.mine.forEachIndexed { i, t -> Mine(t, i, state.mine.size, onOwn, onStop, onMove) } }
                SectionTitle(stringResource(R.string.track_add))
                Text(stringResource(if (state.full) R.string.track_full else R.string.track_note), Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = if (refused) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Tiles(state.more, 3) { t, m ->
                    Surface({ if (state.full) asked = true else onStart(t.id) }, m.alpha(if (state.full) .55f else 1f), shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        Column(Modifier.heightIn(min = 104.dp).padding(vertical = 8.dp), Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { Face(characterOf(t), Level.Good, tint = t.tint, size = 56.dp); Text(t.name.text(), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center) }
                    }
                }
                Box(Modifier.size(8.dp))
            }
            MainButton(stringResource(R.string.track_own), { if (state.full) asked = true else onOwn(null) }, Modifier.padding(16.dp).navigationBarsPadding())
        }
    }
}

@Composable internal fun TitleBar(title: String, onBack: () -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }

/** One that is asked about. Its handle is dragged, or moved with the actions of the screen reader. */
@Composable private fun Mine(t: Tracker, place: Int, count: Int, onOwn: (String?) -> Unit, onStop: (String) -> Unit, onMove: (String, Int) -> Unit) {
    var height by remember { mutableIntStateOf(1) }; var moved by remember { mutableFloatStateOf(0f) }; var held by remember { mutableStateOf(false) }
    val name = t.name.text(); val drag = rememberDraggableState { moved += it }
    if (place > 0) HorizontalDivider(color = Diary.colors.hairline)
    Row(Modifier.fillMaxWidth().onSizeChanged { height = it.height }.zIndex(if (held) 1f else 0f).graphicsLayer { translationY = moved }.background(MaterialTheme.colorScheme.surfaceContainerLowest).heightIn(min = 70.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Row(Modifier.weight(1f).then(if (t.own) Modifier.clickable(onClickLabel = stringResource(R.string.track_edit, name), role = Role.Button) { onOwn(t.id) } else Modifier).heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Face(characterOf(t), Level.Good, tint = t.tint, size = 50.dp)
            Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) { Text(name, style = MaterialTheme.typography.titleSmall); Text(t.question.text(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
        }
        if (count > 1) {
            val up = stringResource(R.string.track_up); val down = stringResource(R.string.track_down); val order = stringResource(R.string.track_order, name)
            Box(Modifier.size(width = 40.dp, height = 48.dp).draggable(drag, Orientation.Vertical, startDragImmediately = true, onDragStarted = { held = true }, onDragStopped = { held = false; val by = (moved / height).roundToInt(); moved = 0f; if (by != 0) onMove(t.id, (place + by).coerceIn(0, count - 1)) })
                .semantics { contentDescription = order; customActions = listOfNotNull(CustomAccessibilityAction(up) { onMove(t.id, place - 1); true }.takeIf { place > 0 }, CustomAccessibilityAction(down) { onMove(t.id, place + 1); true }.takeIf { place < count - 1 }) }.focusable(), Alignment.Center) { Icon(DiaryIcons.Handle, null, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        IconButton({ onStop(t.id) }, Modifier.size(48.dp)) { Icon(DiaryIcons.Close, stringResource(R.string.track_stop, name), Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
