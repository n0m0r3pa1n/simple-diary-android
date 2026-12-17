package com.nmp90.mysimplediary.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.appearance.api.ui.LookKey
import com.nmp90.mysimplediary.navigation.DiaryNavigation
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening
import com.nmp90.mysimplediary.notes.api.ui.RescueKey
import com.nmp90.mysimplediary.richtext.LocalPhotoPath
import com.nmp90.mysimplediary.ui.DiaryLook
import com.nmp90.mysimplediary.ui.DiaryTheme
import com.nmp90.mysimplediary.ui.Palette
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.coroutines.flow.combine

class DiaryActivity : ComponentActivity() {
    private val graph get() = (application as DiaryApplication).graph

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        graph.stacks.restore(savedInstanceState?.getString(HISTORY).orEmpty())
        if (savedInstanceState == null) openFrom(intent)
        val start = combine(graph.appearance.look, graph.appearance.chosen, graph.opening.state) { look, chosen, opening ->
            Start(look, opening == DiaryOpening.State.Opening && !rescued(), when { opening is DiaryOpening.State.Failed || (opening == DiaryOpening.State.Opening && rescued()) -> RescueKey; !chosen -> LookKey(first = true); else -> null })
        }
        setContent {
            val known by start.collectAsStateWithLifecycle(null)
            // The saved choice and the diary are there within a moment. Until then only the window's own color is shown.
            known?.takeIf { !it.opening }?.let { Diary(it) }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable private fun Diary(start: Start) {
        val dark = when (start.look.mode) { LookMode.System -> isSystemInDarkTheme(); LookMode.Light -> false; LookMode.Dark -> true }
        DisposableEffect(dark) { val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT); enableEdgeToEdge(bars, bars); onDispose {} }
        if (graph.stacks.gated == null && start.gate != null) graph.stacks.hold(start.gate)
        LaunchedEffect(start.gate) { if (start.gate != null) graph.stacks.hold(start.gate) else graph.stacks.release() }
        CompositionLocalProvider(LocalMetroViewModelFactory provides graph.metroViewModelFactory, LocalPhotoPath provides graph.photos::path) {
            DiaryTheme(DiaryLook(if (start.look.palette == LookPalette.Rose) Palette.Rose else Palette.Sage, dark, start.look.wallpaper)) {
                val kept = rememberSaveableStateHolder()
                graph.cover.Over { kept.SaveableStateProvider("diary") { DiaryNavigation(graph.stacks, Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).semantics { testTagsAsResourceId = true }, graph.notices) } }
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); openFrom(intent) }
    private fun openFrom(intent: Intent) { intent.getStringExtra(OPEN)?.let(graph.stacks::read)?.let(graph.stacks::openFromOutside) }
    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); outState.putString(HISTORY, graph.stacks.save()) }

    /** While the person tries again, the rescue screen stays instead of blinking. */
    private fun rescued() = graph.stacks.gated == RescueKey
    private class Start(val look: Look, val opening: Boolean, val gate: NavKey?)

    companion object {
        private const val HISTORY = "diary.history"
        /** An address written by [com.nmp90.mysimplediary.navigation.BackStacks.write], put there by a notification or the widget. */
        const val OPEN = "diary.open"
    }
}
