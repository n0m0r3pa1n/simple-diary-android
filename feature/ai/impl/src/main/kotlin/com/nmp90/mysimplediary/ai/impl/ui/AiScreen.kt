package com.nmp90.mysimplediary.ai.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.ai.impl.R
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.HelperState
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.SheetOver
import com.nmp90.mysimplediary.ui.SheetPage
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.math.roundToInt

internal class AiActions(val onBack: () -> Unit = {}, val onBring: (Helper) -> Unit = {}, val onStop: (Helper) -> Unit = {}, val onRemove: (Helper) -> Unit = {}, val onAsk: () -> Unit = {})

@Composable internal fun AiRoute(onBack: () -> Unit, onPlus: () -> Unit, onAsk: () -> Unit, model: AiViewModel = metroViewModel()) { val state by model.state.collectAsStateWithLifecycle(); state?.let { AiScreen(it, AiActions(onBack, { h -> model.bring(h, onPlus) }, model::stop, model::remove, onAsk)) } }

@Composable internal fun AiScreen(state: AiState, actions: AiActions) {
    var removing by rememberSaveable { mutableStateOf<Helper?>(null) }; val roomy = LocalDensity.current.fontScale <= 1.3f
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        if (roomy) Corner(Scene.NookSetup, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.statusBarsPadding().padding(start = 8.dp, top = 8.dp)) { Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) { BackButton(actions.onBack) } }
            if (roomy) Box(Modifier.height(268.dp)) else Box(Modifier.height(8.dp))
            Surface(Modifier.fillMaxWidth().weight(1f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), MaterialTheme.colorScheme.surfaceContainerLowest) { Column(Modifier.navigationBarsPadding()) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 22.dp), Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(stringResource(R.string.ai_reader), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium); Text(stringResource(R.string.ai_reader_about), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
                    for (line in state.lines) { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant); Line(line, state, actions, roomy) { removing = line.helper } }
                }
                MainButton(stringResource(R.string.ai_ask), actions.onAsk, Modifier.padding(horizontal = 20.dp, vertical = 14.dp))
            } }
        }
    }
    removing?.let { h -> SheetOver({ removing = null }) { RemoveSheet(state.lines.first { it.helper == h }, { removing = null; actions.onRemove(h) }) { removing = null } } }
}

private val Helper.title get() = when (this) { Helper.Meaning -> R.string.ai_meaning; Helper.Answers -> R.string.ai_answers }

@Composable private fun Line(line: HelperLine, state: AiState, actions: AiActions, roomy: Boolean, onRemove: () -> Unit) {
    val h = line.helper; val s = line.state; val name = stringResource(h.title)
    val press: Pair<Int, () -> Unit>? = when (s) {
        is HelperState.Off -> (if (s.here > 0) R.string.ai_go_on else R.string.ai_bring) to { actions.onBring(h) }; is HelperState.Waiting, is HelperState.Coming -> R.string.ai_stop to { actions.onStop(h) }
        HelperState.On -> R.string.ai_remove to onRemove; is HelperState.Unfit -> if (s.here) R.string.ai_remove to onRemove else null; HelperState.Checking -> null
    }
    @Composable fun words(m: Modifier) = Column(m, Arrangement.spacedBy(3.dp)) {
        Text(name, style = MaterialTheme.typography.titleMedium); Text(stringResource(if (h == Helper.Meaning) R.string.ai_meaning_about else R.string.ai_answers_about), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(said(line, state), style = MaterialTheme.typography.labelMedium, color = if (s is HelperState.Off && s.failed != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        val part = when (s) { is HelperState.Coming -> s.here; is HelperState.Waiting -> s.here; else -> null }; if (part != null) LinearProgressIndicator({ part }, Modifier.fillMaxWidth().padding(top = 6.dp))
    }
    @Composable fun button() = press?.let { (t, go) -> val text = stringResource(t); Surface(go, shape = RoundedCornerShape(24.dp), color = if (s is HelperState.Off) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) { Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 18.dp, vertical = 12.dp), Alignment.Center) { Text(text, Modifier.semantics { contentDescription = "$text: $name" }, style = MaterialTheme.typography.labelLarge) } } }
    if (roomy) Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { words(Modifier.weight(1f)); button() } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { words(Modifier); button() }
}

/** "165 MB", "2,5 GB": as the shops write it. */
@Composable private fun size(bytes: Long) = android.text.format.Formatter.formatShortFileSize(LocalContext.current, bytes)

@Composable private fun said(line: HelperLine, state: AiState): String { val size = size(line.bytes); return when (val s = line.state) {
    is HelperState.Off -> when (s.failed) { Outcome.Reason.NoSpace -> stringResource(R.string.ai_no_space, size); null -> stringResource(if (line.helper.plus && !state.plus) R.string.ai_size_plus else R.string.ai_size, size); else -> stringResource(R.string.ai_damaged) }
    is HelperState.Waiting -> stringResource(R.string.ai_waiting); is HelperState.Coming -> stringResource(R.string.ai_coming, (s.here * 100).roundToInt(), size); HelperState.Checking -> stringResource(R.string.ai_checking)
    HelperState.On -> if (line.helper == Helper.Meaning && state.left > 0) pluralStringResource(R.plurals.ai_left, state.left, state.left) else if (line.helper.plus && !state.plus) stringResource(R.string.ai_here_plus, size) else stringResource(R.string.ai_here, size)
    is HelperState.Unfit -> stringResource(if (s.why == HelperState.Why.Phone) R.string.ai_not_this_phone else R.string.ai_not_this_language)
} }

/** Asked once, because bringing it back takes time and Wi-Fi. */
@Composable internal fun RemoveSheet(line: HelperLine, onRemove: () -> Unit, onKeep: () -> Unit) = SheetPage(stringResource(R.string.ai_remove_title, stringResource(line.helper.title))) {
    Text(stringResource(R.string.ai_remove_about, size(line.bytes)), style = MaterialTheme.typography.bodyLarge)
    MainButton(stringResource(R.string.ai_remove_yes), onRemove); TextButton(onKeep, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.ai_keep)) }
}
