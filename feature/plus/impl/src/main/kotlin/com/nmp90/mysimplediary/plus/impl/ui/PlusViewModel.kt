package com.nmp90.mysimplediary.plus.impl.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.billing.Bought
import com.nmp90.mysimplediary.billing.Offer
import com.nmp90.mysimplediary.billing.Purchases
import com.nmp90.mysimplediary.billing.Shop
import com.nmp90.mysimplediary.billing.Term
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.plus.impl.domain.Rights
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Offers { data object Asking : Offers; data class There(val all: List<Offer>) : Offers; data class None(val why: Outcome.Reason) : Offers }
/** The last thing that happened, for one sentence on the screen. */
enum class Said { NothingToRestore, NoConnection, NoShop }
data class PlusState(val mine: Purchases = Purchases(), val offers: Offers = Offers.Asking, val chosen: Term = Term.Year, val busy: Boolean = false, val said: Said? = null) { val has get() = mine.subscription || mine.forever }

@AssistedInject
class PlusViewModel(@Assisted key: PlusKey, private val shop: Shop, private val plus: Rights) : ViewModel() {
    private val here = MutableStateFlow(PlusState())
    val state: StateFlow<PlusState?> = combine(here, plus.mine) { h, m -> h.copy(mine = m) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    init { ask(); if (key.restore) restore() }

    fun ask() { here.update { it.copy(offers = Offers.Asking, said = null) }
        viewModelScope.launch { val o = shop.offers(); here.update { s -> when (o) { is Outcome.Done -> s.copy(offers = Offers.There(o.value), chosen = (listOf(s.chosen, Term.Year) + Term.entries).first { t -> o.value.any { it.term == t } }); is Outcome.Failed -> s.copy(offers = Offers.None(o.reason)) } } }
    }
    fun choose(term: Term) = here.update { it.copy(chosen = term) }
    fun buy(from: Activity) = once { when (val b = shop.buy(here.value.chosen, from)) {
        is Outcome.Done -> { if (b.value != Bought.Cancelled) plus.look(); null }
        is Outcome.Failed -> b.reason.said
    } }
    fun restore() = once { when (val p = plus.look()) { is Outcome.Failed -> p.reason.said; is Outcome.Done -> if (p.value.run { subscription || forever || waiting }) null else Said.NothingToRestore } }

    private fun once(work: suspend () -> Said?) { if (here.value.busy) return; here.update { it.copy(busy = true, said = null) }; viewModelScope.launch { val said = work(); here.update { it.copy(busy = false, said = said) } } }
    private val Outcome.Reason.said get() = if (this == Outcome.Reason.NoConnection) Said.NoConnection else Said.NoShop

    @AssistedFactory @ManualViewModelAssistedFactoryKey @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory { fun create(key: PlusKey): PlusViewModel }
}
