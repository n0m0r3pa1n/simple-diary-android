package com.nmp90.mysimplediary.plus.impl

import android.app.Activity
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.billing.Bought
import com.nmp90.mysimplediary.billing.Offer
import com.nmp90.mysimplediary.billing.Purchases
import com.nmp90.mysimplediary.billing.Shop
import com.nmp90.mysimplediary.billing.Term
import kotlinx.coroutines.flow.MutableSharedFlow

val Prices = listOf(Offer(Term.Month, "€2.99", 2_990_000, "EUR"), Offer(Term.Year, "€19.99", 19_990_000, "EUR", 7), Offer(Term.Forever, "€39.99", 39_990_000, "EUR"))

class FakeShop(var mine: Purchases = Purchases(), var offers: Outcome<List<Offer>> = Outcome.Done(Prices)) : Shop {
    override val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 4); var broken: Outcome.Reason? = null; var answer: Outcome<Bought> = Outcome.Done(Bought.Yes); val asked = ArrayList<Term>()
    override suspend fun offers() = broken?.let { Outcome.Failed(it) } ?: offers
    override suspend fun purchases() = broken?.let { Outcome.Failed(it) } ?: Outcome.Done(mine)
    override suspend fun buy(term: Term, from: Activity): Outcome<Bought> { asked += term; when ((answer as? Outcome.Done)?.value) { Bought.Yes -> mine = if (term == Term.Forever) mine.copy(forever = true) else mine.copy(subscription = true); Bought.Waiting -> mine = mine.copy(waiting = true); else -> Unit }; return answer }
}
