package com.nmp90.mysimplediary.tracking.impl.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.FaceRow
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.ui.TrackKey
import com.nmp90.mysimplediary.tracking.impl.R
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.SheetPage
import com.nmp90.mysimplediary.ui.dayText
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.datetime.LocalDate
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Composable internal fun TrackRoute(key: TrackKey, onDone: () -> Unit, name: String = rememberSaveable { Uuid.random().toHexString() }, model: MarkViewModel = assistedMetroViewModel<MarkViewModel, MarkViewModel.Factory> { create(key, name) }) {
    val tracker by model.tracker.collectAsStateWithLifecycle()
    tracker?.let { t -> TrackSheet(t, model.day) { level, words -> model.save(level, words, onDone) } }
}

/** A face, a few words, or both. Pressing the chosen face again takes it back. */
@Composable internal fun TrackSheet(tracker: Tracker, day: LocalDate?, onSave: (Int?, String) -> Unit) {
    var level by rememberSaveable { mutableStateOf<Int?>(null) }; var words by rememberSaveable { mutableStateOf("") }; var pressed by rememberSaveable { mutableStateOf(false) }
    SheetPage(tracker.question.text()) {
        if (day != null) Text(dayText(day), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        FaceRow(characterOf(tracker), tracker.tint, level?.let(Level::of)) { level = if (level == it.number) null else it.number }
        val paper = MaterialTheme.colorScheme.surfaceContainer; val none = Color.Transparent
        TextField(words, { words = it }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.mark_words)) }, textStyle = EntryFont.Friendly.text(16), shape = RoundedCornerShape(20.dp), maxLines = 5,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), colors = TextFieldDefaults.colors(focusedContainerColor = paper, unfocusedContainerColor = paper, focusedIndicatorColor = none, unfocusedIndicatorColor = none))
        MainButton(stringResource(R.string.mark_save), { pressed = true; onSave(level, words) }, enabled = !pressed && (level != null || words.isNotBlank()))
    }
}

internal fun characterOf(t: Tracker) = Character.of(t.character) ?: Character.Cat
