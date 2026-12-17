package com.nmp90.mysimplediary.yourdata.impl.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.api.domain.TrashRepository
import com.nmp90.mysimplediary.notes.api.domain.WholeDiary
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.yourdata.impl.domain.Exporter
import com.nmp90.mysimplediary.yourdata.impl.domain.Format
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ExportState { data object Waiting : ExportState; data class Writing(val progress: Float) : ExportState; data object Done : ExportState; data class Failed(val reason: Outcome.Reason) : ExportState }
data class YourDataState(val entries: Int, val deleted: Int, val export: ExportState = ExportState.Waiting, val plus: Boolean = false)

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class YourDataViewModel(diary: WholeDiary, trash: TrashRepository, private val exporter: Exporter, plus: Plus) : ViewModel() {
    private val export = MutableStateFlow<ExportState>(ExportState.Waiting)
    val state: StateFlow<YourDataState?> = combine(diary.size, trash.deleted, export, plus.active) { n, d, e, has -> YourDataState(n, d.size, e, has) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun export(address: String, format: Format) {
        if (export.value is ExportState.Writing) return; export.value = ExportState.Writing(0f)
        viewModelScope.launch { export.value = when (val r = exporter.export(address, format) { export.value = ExportState.Writing(it) }) { is Outcome.Done -> ExportState.Done; is Outcome.Failed -> ExportState.Failed(r.reason) } }
    }
}
