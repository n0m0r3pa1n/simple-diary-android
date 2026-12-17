package com.nmp90.mysimplediary.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.nmp90.mysimplediary.base.Outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * Google Play. A purchase is told to Google as received the first time it is seen, otherwise the money goes back after three days.
 * [connect] makes the client; tests give their own.
 */
class PlayShop(private val goods: Goods, private val connect: (PurchasesUpdatedListener) -> BillingClient) : Shop {
    constructor(context: Context, goods: Goods) : this(goods, { listener ->
        BillingClient.newBuilder(context).setListener(listener).enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()).enableAutoServiceReconnection().build()
    })

    override val changes: Flow<Unit> field = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val opening = Mutex()
    private var buying: Continuation<Outcome<Bought>>? = null
    private val client by lazy { connect(PurchasesUpdatedListener { result, purchases -> bought(result, purchases.orEmpty()) }) }

    private fun bought(result: BillingResult, purchases: List<Purchase>) {
        changes.tryEmit(Unit)
        val waiting = buying ?: return; buying = null
        waiting.resume(when (result.responseCode) {
            BillingResponseCode.OK -> Outcome.Done(if (purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }) Bought.Waiting else Bought.Yes)
            BillingResponseCode.ITEM_ALREADY_OWNED -> Outcome.Done(Bought.Yes)
            BillingResponseCode.USER_CANCELED -> Outcome.Done(Bought.Cancelled)
            else -> result.failed()
        })
    }

    private suspend fun <T> open(then: suspend (BillingClient) -> Outcome<T>): Outcome<T> {
        val result = opening.withLock { if (client.isReady) null else suspendCoroutine<BillingResult> { go ->
            var told = false
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) { if (!told) { told = true; go.resume(result) } }
                // Calls that come later connect again by themselves.
                override fun onBillingServiceDisconnected() = Unit
            })
        } }
        return if (result == null || result.ok) then(client) else result.failed()
    }

    override suspend fun offers(): Outcome<List<Offer>> = details().let { d -> when (d) { is Outcome.Failed -> d; is Outcome.Done -> d.value.map { it.offer }.let { if (it.isEmpty()) Outcome.Failed(Outcome.Reason.NotAllowed) else Outcome.Done(it) } } }

    private class ForSale(val offer: Offer, val details: ProductDetails, val token: String?)
    private suspend fun details(): Outcome<List<ForSale>> = open { c ->
        val all = ArrayList<ForSale>()
        // Play answers for one type at a time.
        for ((type, id) in listOf(ProductType.SUBS to goods.subscription, ProductType.INAPP to goods.forever)) {
            val ask = QueryProductDetailsParams.newBuilder().setProductList(listOf(QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(type).build())).build()
            val (result, found) = suspendCoroutine { go -> c.queryProductDetailsAsync(ask) { r, d -> go.resume(r to d.productDetailsList) } }
            if (!result.ok) return@open result.failed(); for (d in found) all += if (type == ProductType.SUBS) plans(d) else listOfNotNull(forever(d))
        }
        Outcome.Done(all.sortedBy { it.offer.term })
    }
    private fun plans(d: ProductDetails): List<ForSale> = listOf(Term.Month to goods.monthly, Term.Year to goods.yearly).mapNotNull { (term, plan) ->
        // Play lists only what this person may take, so a trial that was used once is not here.
        val best = d.subscriptionOfferDetails.orEmpty().filter { it.basePlanId == plan }.maxByOrNull { o -> o.pricingPhases.pricingPhaseList.filter { it.priceAmountMicros == 0L }.sumOf { days(it.billingPeriod) * it.billingCycleCount } } ?: return@mapNotNull null
        val phases = best.pricingPhases.pricingPhaseList; val usual = phases.last()
        ForSale(Offer(term, usual.formattedPrice, usual.priceAmountMicros, usual.priceCurrencyCode, phases.filter { it.priceAmountMicros == 0L }.sumOf { days(it.billingPeriod) * it.billingCycleCount }), d, best.offerToken)
    }
    private fun forever(d: ProductDetails): ForSale? = d.oneTimePurchaseOfferDetails?.let { ForSale(Offer(Term.Forever, it.formattedPrice, it.priceAmountMicros, it.priceCurrencyCode), d, it.offerToken) }

    override suspend fun purchases(): Outcome<Purchases> = open { c ->
        val mine = ArrayList<Purchase>()
        for (type in listOf(ProductType.SUBS, ProductType.INAPP)) {
            val (result, found) = suspendCoroutine { go -> c.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(type).build()) { r, p -> go.resume(r to p) } }
            if (!result.ok) return@open result.failed(); mine += found
        }
        val paid = mine.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        // When this fails it is tried again the next time; the person has what was paid for either way.
        for (p in paid) if (!p.isAcknowledged) suspendCoroutine { go -> c.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { go.resume(Unit) } }
        Outcome.Done(Purchases(paid.any { it.has(goods.subscription) }, paid.any { it.has(goods.forever) }, mine.any { it.purchaseState == Purchase.PurchaseState.PENDING }))
    }

    override suspend fun buy(term: Term, from: Activity): Outcome<Bought> {
        val item = when (val d = details()) { is Outcome.Failed -> return d; is Outcome.Done -> d.value.firstOrNull { it.offer.term == term } ?: return Outcome.Failed(Outcome.Reason.NotAllowed) }
        val what = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(item.details).apply { item.token?.let(::setOfferToken) }.build()
        return withContext(Dispatchers.Main.immediate) { suspendCoroutine { go ->
            buying?.resume(Outcome.Done(Bought.Cancelled)); buying = go
            val started = client.launchBillingFlow(from, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(what)).build())
            // When it does not open, nobody else will answer.
            if (!started.ok) bought(started, emptyList())
        } }
    }
}

private fun Purchase.has(id: String) = productsList.any { it.productId == id }
private val BillingResult.ok get() = responseCode == BillingResponseCode.OK
private fun BillingResult.failed() = Outcome.Failed(when (responseCode) { BillingResponseCode.NETWORK_ERROR, BillingResponseCode.SERVICE_UNAVAILABLE, BillingResponseCode.SERVICE_DISCONNECTED, BillingResponseCode.ERROR -> Outcome.Reason.NoConnection; else -> Outcome.Reason.NotAllowed })

/** The length of "P1W" or "P7D" in days. */
internal fun days(period: String): Int = Regex("(\\d+)([DWMY])").findAll(period).sumOf { it.groupValues[1].toInt() * when (it.groupValues[2]) { "D" -> 1; "W" -> 7; "M" -> 30; else -> 365 } }
