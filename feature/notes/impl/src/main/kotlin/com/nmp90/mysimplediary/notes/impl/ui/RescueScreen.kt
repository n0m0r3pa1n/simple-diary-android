package com.nmp90.mysimplediary.notes.impl.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.impl.R
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.MainButton
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable internal fun RescueRoute(model: RescueViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val name = stringResource(R.string.notes_rescue_file)
    val place = rememberLauncherForActivityResult(CreateDocument("text/markdown")) { model.save(it?.toString()) }
    RescueScreen(state, model::tryAgain) { place.launch(name) }
}

@Composable internal fun RescueScreen(state: RescueState, onTryAgain: () -> Unit, onSave: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        Corner(Scene.Chest, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp), Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.notes_rescue_title), Modifier.padding(top = 28.dp).semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(if (state.reason == Outcome.Reason.NoSpace) R.string.notes_rescue_no_space else R.string.notes_rescue_damaged), style = MaterialTheme.typography.bodyLarge)
            MainButton(stringResource(if (state.trying) R.string.notes_rescue_trying else R.string.notes_rescue_again), onTryAgain, Modifier.padding(top = 10.dp), enabled = !state.trying)
            TextButton(onSave, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.notes_rescue_save), style = MaterialTheme.typography.labelLarge) }
            if (state.saved != RescueState.Saved.No) Text(stringResource(if (state.saved == RescueState.Saved.Yes) R.string.notes_rescue_saved else R.string.notes_rescue_not_saved), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
