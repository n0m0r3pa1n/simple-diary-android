package com.nmp90.mysimplediary.dictation.impl.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.dictation.api.ui.DictateKey
import com.nmp90.mysimplediary.dictation.impl.R
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.ui.ChoiceDot
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.SheetOver
import com.nmp90.mysimplediary.ui.SheetPage
import com.nmp90.mysimplediary.ui.dayText
import com.nmp90.mysimplediary.ui.shortDayText
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import java.util.Locale
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal class DictateActions(val onClose: () -> Unit = {}, val onAllow: () -> Unit = {}, val onListen: () -> Unit = {}, val onPause: () -> Unit = {}, val onDone: () -> Unit = {}, val onSpeak: (String) -> Unit = {}, val onSettings: () -> Unit = {})

private fun Context.mayListen() = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/** [onDone] gets the entry to go on with, or null when nothing was said. */
@OptIn(ExperimentalUuidApi::class)
@Composable internal fun DictateRoute(key: DictateKey, onDone: (Long?) -> Unit, name: String = rememberSaveable { Uuid.random().toHexString() }, own: String = LocalConfiguration.current.locales[0].toLanguageTag(),
    model: DictateViewModel = assistedMetroViewModel<DictateViewModel, DictateViewModel.Factory> { create(key, name, own) }) {
    val state by model.state.collectAsStateWithLifecycle(); val context = LocalContext.current; val view = LocalView.current; var begun by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes -> begun = true; if (yes) { model.agree(); model.listen() } else model.refused() }
    fun listen() { begun = true; if (context.mayListen()) { model.agree(); model.listen() } else ask.launch(Manifest.permission.RECORD_AUDIO) }
    // Whoever has agreed before came here to talk, so it begins at once, but only once: a microphone that was turned off stays off.
    LaunchedEffect(state.step) { if (!begun && state.step == Step.Paused) listen(); view.keepScreenOn = state.step == Step.Listening }
    // Nothing is heard while the diary is not in sight, also when the phone rings.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { if (state.step == Step.Listening) model.pause() }
    val done = { model.finish(onDone) }; BackHandler { done() }
    DictateScreen(state, DictateActions(done, ::listen, ::listen, model::pause, done, model::speak) { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) })
}

@Composable internal fun DictateScreen(state: DictateState, actions: DictateActions) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) { when (state.step) { Step.Opening -> Unit; Step.Intro -> Intro(state, actions) { choosing = true }; else -> { if (LocalDensity.current.fontScale <= 1.3f) Corner(Scene.ListeningCat, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter); Talking(state, actions) { choosing = true } } } }
    if (choosing) SheetOver({ choosing = false }) { LanguagesSheet(state) { choosing = false; actions.onSpeak(it) } }
}

/** "Български", "English (United States)": each in its own words. */
internal fun languageName(tag: String): String = Locale.forLanguageTag(tag).let { l -> l.getDisplayLanguage(l).replaceFirstChar { it.titlecase(l) } }

/** Said before the first time, because a voice is more than a text. */
@Composable private fun Intro(state: DictateState, actions: DictateActions, onLanguage: () -> Unit) {
    val roomy = LocalDensity.current.fontScale <= 1.3f; if (roomy) Corner(Scene.ListeningIntro, Modifier.fillMaxSize())
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        IconButton(actions.onClose, Modifier.padding(4.dp).size(48.dp)) { Icon(DiaryIcons.Close, stringResource(R.string.dictate_close)) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), Arrangement.spacedBy(16.dp)) {
            if (roomy) Box(Modifier.padding(top = 32.dp, bottom = 12.dp).size(88.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), Alignment.Center) { Icon(DiaryIcons.Microphone, null, Modifier.size(38.dp), MaterialTheme.colorScheme.onPrimaryContainer) }
            Text(stringResource(R.string.dictate_intro), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            Point(DiaryIcons.Bullets, R.string.dictate_text_only, R.string.dictate_text_only_detail); if (state.online) Point(DiaryIcons.Cloud, R.string.dictate_online, R.string.dictate_online_detail) else Point(DiaryIcons.Lock, R.string.dictate_on_phone, R.string.dictate_on_phone_detail); Point(DiaryIcons.Pen, R.string.dictate_edit, R.string.dictate_edit_detail)
            Surface(onLanguage, Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) { Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(stringResource(R.string.dictate_speak), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall); Text(languageName(state.language), style = MaterialTheme.typography.titleSmall) }; Icon(DiaryIcons.Down, null, Modifier.size(20.dp)) } }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 10.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) { MainButton(stringResource(R.string.dictate_allow), actions.onAllow); TextButton(actions.onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.dictate_rather_type)) } }
    }
}

@Composable private fun Point(icon: ImageVector, title: Int, detail: Int) = Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape), Alignment.Center) { Icon(icon, null, Modifier.size(20.dp)) }
    Column(Modifier.weight(1f)) { Text(stringResource(title), style = MaterialTheme.typography.titleSmall); Text(stringResource(detail), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
}

@Composable private fun Talking(state: DictateState, actions: DictateActions, onLanguage: () -> Unit) = Column(Modifier.fillMaxSize().statusBarsPadding()) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        IconButton(actions.onClose, Modifier.size(48.dp)) { Icon(DiaryIcons.Close, stringResource(R.string.dictate_close)) }; Text(if (LocalDensity.current.fontScale > 1.3f) shortDayText(state.day, state.day) else dayText(state.day), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Surface(onLanguage, Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) { Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Text(languageName(state.language), style = MaterialTheme.typography.labelMedium); Icon(DiaryIcons.Down, null, Modifier.size(18.dp)) } }
    }
    Box(Modifier.weight(1f)) {
        // The newest words are always in sight.
        val scroll = rememberScrollState(); LaunchedEffect(state.text, state.maybe) { scroll.animateScrollTo(scroll.maxValue) }; val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 12.dp)) { if (state.text.isNotEmpty() || state.maybe.isNotEmpty()) Text(buildAnnotatedString { append(state.text); if (state.maybe.isNotEmpty()) { if (state.text.isNotEmpty()) append(" "); withStyle(SpanStyle(quiet)) { append(state.maybe) } } }, style = EntryFont.Friendly.text(21)) }
    }
    // As high as the cat behind it needs, so that it sits on the edge.
    Surface(Modifier.fillMaxWidth().heightIn(min = 246.dp), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), MaterialTheme.colorScheme.surface) { Column(Modifier.navigationBarsPadding().padding(24.dp), Arrangement.spacedBy(12.dp, Alignment.Bottom), Alignment.CenterHorizontally) { Below(state, actions) } }
}

@Composable private fun Below(state: DictateState, actions: DictateActions) {
    if (state.step == Step.Listening || state.step == Step.Paused) Waves(if (state.step == Step.Listening) state.loud else 0f)
    val (title, about) = when (state.step) {
        Step.Listening -> R.string.dictate_listening to R.string.dictate_listening_detail; Step.Offline -> R.string.dictate_offline to R.string.dictate_offline_detail; Step.NoMicrophone -> R.string.dictate_no_microphone to R.string.dictate_no_microphone_detail; Step.Broken -> R.string.dictate_broken to R.string.dictate_broken_detail
        else -> R.string.dictate_paused to if (state.quiet) R.string.dictate_quiet else R.string.dictate_paused_detail
    }
    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) { Text(stringResource(title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center); Text(stringResource(about), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
    val first: Pair<Int, () -> Unit> = when (state.step) { Step.Listening -> R.string.dictate_pause to actions.onPause; Step.NoMicrophone -> R.string.dictate_settings to actions.onSettings; Step.Paused -> R.string.dictate_go_on to actions.onListen; else -> R.string.dictate_again to actions.onListen }
    val last = if (state.step == Step.Listening || state.step == Step.Paused) R.string.dictate_done else R.string.dictate_keep_typing
    @Composable fun other(m: Modifier) = Surface(first.second, m.heightIn(min = 56.dp), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) { Box(Modifier.padding(horizontal = 12.dp, vertical = 14.dp), Alignment.Center) { Text(stringResource(first.first), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) } }
    if (LocalDensity.current.fontScale > 1.3f) { other(Modifier.fillMaxWidth()); MainButton(stringResource(last), actions.onDone) } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { other(Modifier.weight(1f)); MainButton(stringResource(last), actions.onDone, Modifier.weight(1f)) }
}

/** The last moments of the voice, the newest on the right. It shows that something is heard, and is not a recording. */
@Composable private fun Waves(loud: Float) {
    val past = remember { mutableStateListOf<Float>().apply { repeat(BARS) { add(0f) } } }; LaunchedEffect(loud) { past.removeAt(0); past.add(loud) }
    Row(Modifier.height(48.dp).clearAndSetSemantics {}, Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { for (l in past) Box(Modifier.width(5.dp).height((6 + 40 * l).dp).background(MaterialTheme.colorScheme.primary, CircleShape)) }
}
private const val BARS = 25

@Composable internal fun LanguagesSheet(state: DictateState, onPick: (String) -> Unit) = SheetPage(stringResource(R.string.dictate_speak)) {
    Column(Modifier.selectableGroup()) { for (l in state.languages) Row(Modifier.fillMaxWidth().selectable(l == state.language, role = Role.RadioButton) { onPick(l) }.heightIn(min = 52.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { ChoiceDot(l == state.language); Text(languageName(l), style = MaterialTheme.typography.titleSmall) } }
}
