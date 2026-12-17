package com.nmp90.mysimplediary.yourdata.impl.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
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
import com.nmp90.mysimplediary.notes.api.domain.TrashRepository
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Badge
import com.nmp90.mysimplediary.ui.ChoiceBar
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.yourdata.impl.R
import com.nmp90.mysimplediary.yourdata.impl.domain.Format
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.datetime.LocalDate

@Composable internal fun YourDataRoute(today: () -> LocalDate, onBack: () -> Unit, onDeleted: () -> Unit, onBackup: () -> Unit, onBringBack: () -> Unit, onBook: (Boolean) -> Unit, model: YourDataViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle(); var format by rememberSaveable { mutableStateOf(Format.Markdown) }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { if (it != null) model.export(it.toString(), format) }
    state?.let { s -> YourDataScreen(s, format, { format = it }, onBack, { choose.launch("my-diary-${today()}${if (format == Format.Json) "-json" else ""}.zip") }, onDeleted, onBackup, onBringBack) { onBook(s.plus) } }
}

@Composable internal fun YourDataScreen(state: YourDataState, format: Format, onFormat: (Format) -> Unit, onBack: () -> Unit, onExport: () -> Unit, onDeleted: () -> Unit, onBackup: () -> Unit = {}, onBringBack: () -> Unit = {}, onBook: () -> Unit = {}) = Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
    if (LocalDensity.current.fontScale <= 1.3f) Corner(Scene.Chest, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(stringResource(R.string.data_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
            Column(Modifier.padding(horizontal = 4.dp), Arrangement.spacedBy(4.dp)) {
                Text(if (state.entries == 0) stringResource(R.string.data_none) else pluralStringResource(R.plurals.data_entries, state.entries, state.entries), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.data_no_account), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            if (state.entries > 0) DiaryCard { Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp)) { Export(state, format, onFormat, onExport) } }
            DiaryCard {
                if (state.entries > 0) DiaryRow(stringResource(R.string.book_title), detail = stringResource(R.string.book_detail), icon = DiaryIcons.Journal, onClick = onBook) { if (!state.plus) Badge(stringResource(R.string.book_plus)) }
                DiaryRow(stringResource(R.string.data_backup), detail = stringResource(R.string.data_backup_detail), icon = DiaryIcons.Cloud, divided = state.entries > 0, onClick = onBackup)
                DiaryRow(stringResource(R.string.data_bring_back), detail = stringResource(R.string.data_bring_back_detail), icon = DiaryIcons.Recent, divided = true, onClick = onBringBack)
                DiaryRow(stringResource(R.string.deleted_title), detail = if (state.deleted == 0) stringResource(R.string.deleted_none) else pluralStringResource(R.plurals.deleted_count, state.deleted, state.deleted, TrashRepository.DAYS), icon = DiaryIcons.Delete, divided = true, onClick = onDeleted)
            }
            Box(Modifier.size(170.dp))
        }
    }
}

@Composable private fun Export(state: YourDataState, format: Format, onFormat: (Format) -> Unit, onExport: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) { Text(stringResource(R.string.export_title), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium); Text(stringResource(R.string.export_free), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall) }
    ChoiceBar(Format.entries, format, onFormat) { stringResource(if (it == Format.Markdown) R.string.export_markdown else R.string.export_json) }
    Text(stringResource(if (format == Format.Markdown) R.string.export_markdown_detail else R.string.export_json_detail), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    val e = state.export; val said = when (e) { ExportState.Done -> R.string.export_done; is ExportState.Failed -> if (e.reason == Outcome.Reason.NoSpace) R.string.export_no_space else R.string.export_not_allowed; is ExportState.Writing -> R.string.export_working; ExportState.Waiting -> null }
    if (said != null) Text(stringResource(said), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = if (e is ExportState.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
    if (e is ExportState.Writing) LinearProgressIndicator({ e.progress }, Modifier.fillMaxWidth())
    MainButton(pluralStringResource(R.plurals.export_button, state.entries, state.entries), onExport, enabled = e !is ExportState.Writing)
}
