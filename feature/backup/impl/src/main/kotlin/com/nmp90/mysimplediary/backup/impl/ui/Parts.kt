package com.nmp90.mysimplediary.backup.impl.ui

import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.backup.impl.R
import com.nmp90.mysimplediary.backup.impl.domain.Copy
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.ChoiceDot
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.pastDayText
import com.nmp90.mysimplediary.ui.shortDayText
import com.nmp90.mysimplediary.ui.timeText
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil

/** Shows the question of Google when it has one, and takes the answer back. */
@Composable internal fun Asking(gate: Gate) {
    val scope = rememberCoroutineScope(); val ask: ManagedActivityResultLauncher<IntentSenderRequest, ActivityResult> = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { scope.launch { gate.answered(it.data) } }
    LaunchedEffect(gate) { gate.screens.collect { ask.launch(IntentSenderRequest.Builder(it).build()) } }
}

/** A page of the backup: what it is about on top, the words in the middle, and one button below. The scene stands where there are no words. */
@Composable internal fun Page(title: String, onBack: () -> Unit, scene: Scene?, foot: @Composable ColumnScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxSize().background(Diary.colors.room).statusBarsPadding()) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(title, style = MaterialTheme.typography.titleLarge) }
    Box(Modifier.weight(1f)) {
        val roomy = scene != null && LocalDensity.current.fontScale <= 1.3f; if (scene != null && roomy) Corner(scene, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) { content(); Box(Modifier.size(if (roomy) 150.dp else 12.dp)) }
    }
    Column(Modifier.imePadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally, foot)
}

@Composable internal fun Head(text: String) = Text(text, Modifier.padding(horizontal = 4.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
@Composable internal fun Quiet(text: String) = Text(text, Modifier.padding(horizontal = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
@Composable internal fun Wrong(text: String) = Text(text, Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
internal val Outcome.Reason.said get() = when (this) { Outcome.Reason.NoConnection -> R.string.backup_no_connection; Outcome.Reason.NotAllowed -> R.string.backup_not_allowed; Outcome.Reason.NoSpace -> R.string.backup_no_space; Outcome.Reason.Damaged -> R.string.backup_damaged }

/** Hidden, with a word beside it that shows it: a long password typed blindly twice is how people lose them. */
@Composable internal fun Secret(value: TextFieldState, label: String, hint: String? = null, last: Boolean = true, onDone: () -> Unit = {}) {
    var shown by rememberSaveable { mutableStateOf(false) }
    OutlinedSecureTextField(value, Modifier.fillMaxWidth(), label = { Text(label) }, supportingText = hint?.let { { Text(it) } }, textObfuscationMode = if (shown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        trailingIcon = { TextButton({ shown = !shown }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (shown) R.string.backup_hide else R.string.backup_show)) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (last) ImeAction.Done else ImeAction.Next), onKeyboardAction = { usual -> if (last) onDone() else usual() }, shape = RoundedCornerShape(16.dp))
}

/** The words are copied from paper, so they are seen while they are written. */
@Composable internal fun SpareWords(value: TextFieldState, label: String) = OutlinedTextField(value, Modifier.fillMaxWidth(), label = { Text(label) }, lineLimits = TextFieldLineLimits.MultiLine(2, 4), keyboardOptions = KeyboardOptions(autoCorrectEnabled = false), shape = RoundedCornerShape(16.dp))

@Composable internal fun momentText(at: LocalDateTime, today: LocalDate): String = "${if (at.date.daysUntil(today) > 1) shortDayText(at.date, today) else pastDayText(at.date, today)}, ${timeText(at.time)}"

@Composable internal fun Copies(all: List<Shown>, chosen: String?, today: LocalDate, onChoose: (Copy) -> Unit) = DiaryCard { Column(Modifier.selectableGroup()) {
    all.forEachIndexed { i, c -> if (i > 0) HorizontalDivider(color = Diary.colors.hairline)
        val entries = pluralStringResource(R.plurals.backup_entries, c.copy.entries, c.copy.entries); val large = LocalDensity.current.fontScale > 1.3f
        Row(Modifier.fillMaxWidth().selectable(c.copy.name == chosen, role = Role.RadioButton) { onChoose(c.copy) }.heightIn(min = 56.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            ChoiceDot(c.copy.name == chosen); Column(Modifier.weight(1f)) { Text(momentText(c.at, today), style = MaterialTheme.typography.titleSmall); if (large) Text(entries, style = MaterialTheme.typography.bodySmall) }; if (!large) Text(entries, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
} }
