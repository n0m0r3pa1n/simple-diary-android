package com.nmp90.mysimplediary.ai.impl.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.ai.impl.domain.Catalogue
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.HelperState
import com.nmp90.mysimplediary.ai.impl.domain.Helpers
import com.nmp90.mysimplediary.ai.impl.domain.StillToRead
import com.nmp90.mysimplediary.plus.api.domain.Plus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable data class HelperLine(val helper: Helper, val state: HelperState, val bytes: Long)
/** [left] entries are not read yet. */
@Immutable data class AiState(val lines: List<HelperLine>, val plus: Boolean = false, val left: Int = 0)

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class AiViewModel(private val helpers: Helpers, private val plus: Plus, still: StillToRead, catalogue: Catalogue) : ViewModel() {
    val state: StateFlow<AiState?> = combine(combine(Helper.entries.map { h -> helpers.state(h) }) { all -> Helper.entries.mapIndexed { i, h -> HelperLine(h, all[i], catalogue.of(h).bytes) } }, plus.active, still.left, ::AiState).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    /** What comes with Plus is not brought before there is Plus: gigabytes that cannot be used are a bad surprise. */
    fun bring(helper: Helper, more: () -> Unit) { viewModelScope.launch { if (helper.plus && !plus.active.first()) more() else helpers.bring(helper) } }
    fun stop(helper: Helper) { viewModelScope.launch { helpers.stop(helper) } }
    fun remove(helper: Helper) { viewModelScope.launch { helpers.remove(helper) } }
}
