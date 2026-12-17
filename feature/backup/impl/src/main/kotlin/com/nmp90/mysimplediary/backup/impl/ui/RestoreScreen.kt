package com.nmp90.mysimplediary.backup.impl.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.backup.impl.R
import com.nmp90.mysimplediary.backup.impl.domain.Copy
import com.nmp90.mysimplediary.ui.MainButton
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable internal fun RestoreRoute(onBack: () -> Unit, onDone: () -> Unit, model: RestoreViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle(); val activity = LocalActivity.current; Asking(model.gate)
    RestoreScreen(state, onBack, { model.look(activity) }, model::choose, model::bring, onDone)
}

@Composable internal fun RestoreScreen(state: RestoreState, onBack: () -> Unit, onLook: () -> Unit, onChoose: (Copy) -> Unit, onBring: (String) -> Unit, onDone: () -> Unit) {
    val typed = rememberTextFieldState(); val secret = typed.text.toString(); var byWords by rememberSaveable { mutableStateOf(false) }; val copies = state.copies
    Page(stringResource(R.string.restore_title), onBack, Scene.Restore, {
        if (state.busy) state.progress.let { if (it == null) LinearProgressIndicator(Modifier.fillMaxWidth()) else LinearProgressIndicator({ it }, Modifier.fillMaxWidth()) }
        when { state.entries != null -> MainButton(stringResource(R.string.restore_open), onDone); copies.isNullOrEmpty() -> MainButton(stringResource(R.string.restore_look), onLook, enabled = !state.busy); else -> MainButton(stringResource(R.string.restore_bring), { onBring(secret) }, enabled = secret.isNotBlank() && !state.busy) }
    }) {
        when {
            state.entries != null -> { Head(stringResource(R.string.restore_done)); Quiet(if (state.entries == 0) stringResource(R.string.restore_nothing_new) else pluralStringResource(R.plurals.restore_added, state.entries, state.entries)); Quiet(stringResource(R.string.restore_goes_on)) }
            copies == null -> { Head(stringResource(R.string.restore_start)); Quiet(stringResource(R.string.restore_start_about)) }
            copies.isEmpty() -> { Head(stringResource(R.string.restore_none)); Quiet(stringResource(R.string.restore_none_about)) }
            else -> {
                Head(stringResource(R.string.restore_found)); Copies(copies, state.chosen, state.today, onChoose)
                // The same field takes both; the second look only makes room for eight words.
                if (byWords) SpareWords(typed, stringResource(R.string.restore_words)) else Secret(typed, stringResource(R.string.restore_password)) { if (secret.isNotBlank() && !state.busy) onBring(secret) }
                if (state.wrong) Wrong(stringResource(if (byWords) R.string.restore_wrong_words else R.string.restore_wrong)); if (state.tooNew) Wrong(stringResource(R.string.restore_too_new))
                TextButton({ byWords = !byWords; typed.clearText() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (byWords) R.string.restore_use_password else R.string.restore_use_words)) }
                Quiet(stringResource(R.string.restore_nothing_lost))
            }
        }
        state.failed?.let { Wrong(stringResource(it.said)) }
    }
}
