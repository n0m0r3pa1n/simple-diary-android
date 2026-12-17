@file:Suppress("DEPRECATION")

package com.nmp90.mysimplediary.billing

import android.app.Activity
import com.android.billingclient.api.*
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.base.Outcome.Reason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private fun result(code: Int) = BillingResult.newBuilder().setResponseCode(code).build()

/** Talks like the library of Google: the same texts that Google Play sends, read by its own classes. */
private class FakeClient(val listener: PurchasesUpdatedListener) {
    var connects = BillingResponseCode.OK; var answers = BillingResponseCode.OK; var opens = BillingResponseCode.OK; var ready = false; var connected = 0
    var products = listOf<ProductDetails>(); var purchases = listOf<Pair<String, Purchase>>(); val acknowledged = ArrayList<String>(); val bought = ArrayList<BillingFlowParams>()
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35])
class PlayShopTest {
    private lateinit var google: FakeClient
    private val shop = PlayShop(Goods("diary_plus", "monthly", "yearly", "diary_plus_lifetime")) { l -> FakeClient(l).also { google = it; setUp(it) }.let(::clientOf) }
    private var setUp: (FakeClient) -> Unit = { it.products = listOf(subscription(), forever()) }
    private val here by lazy { Robolectric.buildActivity(Activity::class.java).get() }
    @Before fun begin() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun end() = Dispatchers.resetMain()

    private fun details(json: String): ProductDetails = ProductDetails::class.java.getDeclaredConstructor(String::class.java).apply { isAccessible = true }.newInstance(json)
    private fun phase(price: String, micros: Long, period: String, cycles: Int = 0, mode: Int = 1) = """{"priceAmountMicros":$micros,"priceCurrencyCode":"EUR","formattedPrice":"$price","billingPeriod":"$period","recurrenceMode":$mode,"billingCycleCount":$cycles}"""
    private fun plan(id: String, token: String, vararg phases: String, offer: String? = null) = """{"offerIdToken":"$token","basePlanId":"$id",${offer?.let { "\"offerId\":\"$it\"," }.orEmpty()}"pricingPhases":[${phases.joinToString()}],"offerTags":[]}"""
    private fun subscription(trial: Boolean = true) = details("""{"productId":"diary_plus","type":"subs","title":"Plus","name":"Plus","description":"","subscriptionOfferDetails":[${listOfNotNull(plan("monthly", "m", phase("€2.99", 2_990_000, "P1M")), plan("yearly", "y", phase("€19.99", 19_990_000, "P1Y")), if (trial) plan("yearly", "t", phase("Free", 0, "P1W", 1, 2), phase("€19.99", 19_990_000, "P1Y"), offer = "trial") else null, plan("old-plan", "o", phase("€1", 1_000_000, "P1M"))).joinToString()}]}""")
    private fun forever() = details("""{"productId":"diary_plus_lifetime","type":"inapp","title":"Plus","name":"Plus","description":"","oneTimePurchaseOfferDetails":{"priceAmountMicros":39990000,"priceCurrencyCode":"EUR","formattedPrice":"€39.99","offerIdToken":"f"}}""")
    private fun purchase(product: String, waiting: Boolean = false, known: Boolean = true) = Purchase("""{"orderId":"1","packageName":"a","productId":"$product","productIds":["$product"],"purchaseTime":1,"purchaseState":${if (waiting) 4 else 0},"purchaseToken":"token-$product","acknowledged":$known}""", "")

    @Test fun `prices, the trial and the plans come from Google`() = runBlocking<Unit> {
        assertThat(shop.offers()).isEqualTo(Outcome.Done(listOf(Offer(Term.Month, "€2.99", 2_990_000, "EUR"), Offer(Term.Year, "€19.99", 19_990_000, "EUR", 7), Offer(Term.Forever, "€39.99", 39_990_000, "EUR"))))
        google.products = listOf(subscription(trial = false)); assertThat((shop.offers() as Outcome.Done).value.map { it.trialDays }).containsExactly(0, 0); assertThat(google.connected).isEqualTo(1)
    }
    @Test fun `nothing for sale, no shop and no internet are told apart`() = runBlocking<Unit> {
        setUp = {}; assertThat(shop.offers()).isEqualTo(Outcome.Failed(Reason.NotAllowed))
        for ((code, why) in mapOf(BillingResponseCode.NETWORK_ERROR to Reason.NoConnection, BillingResponseCode.SERVICE_UNAVAILABLE to Reason.NoConnection, BillingResponseCode.BILLING_UNAVAILABLE to Reason.NotAllowed)) { google.answers = code; assertThat(shop.offers()).isEqualTo(Outcome.Failed(why)); assertThat(shop.purchases()).isEqualTo(Outcome.Failed(why)); assertThat(shop.buy(Term.Month, here)).isEqualTo(Outcome.Failed(why)) }
        google.ready = false; google.connects = BillingResponseCode.BILLING_UNAVAILABLE; assertThat(shop.purchases()).isEqualTo(Outcome.Failed(Reason.NotAllowed))
    }
    @Test fun `what was bought is told to Google as received, once`() = runBlocking<Unit> {
        setUp = { it.purchases = listOf("subs" to purchase("diary_plus", known = false), "inapp" to purchase("something-else")) }
        assertThat(shop.purchases()).isEqualTo(Outcome.Done(Purchases(subscription = true))); assertThat(google.acknowledged).containsExactly("token-diary_plus")
        google.purchases = listOf("inapp" to purchase("diary_plus_lifetime")); assertThat(shop.purchases()).isEqualTo(Outcome.Done(Purchases(forever = true))); assertThat(google.acknowledged).hasSize(1)
    }
    @Test fun `a payment on its way is not a purchase`() = runBlocking<Unit> { setUp = { it.purchases = listOf("inapp" to purchase("diary_plus_lifetime", waiting = true, known = false)) }; assertThat(shop.purchases()).isEqualTo(Outcome.Done(Purchases(waiting = true))); assertThat(google.acknowledged).isEmpty() }
    @Test fun `buying ends as Google says`() = runBlocking<Unit> {
        suspend fun buy(code: Int, vararg p: Purchase): Outcome<Bought> { var said: Outcome<Bought>? = null; val job = launch(Dispatchers.Unconfined) { said = shop.buy(Term.Year, here) }; yield(); google.listener.onPurchasesUpdated(result(code), p.toList()); job.join(); return said!! }
        assertThat(buy(BillingResponseCode.OK, purchase("diary_plus"))).isEqualTo(Outcome.Done(Bought.Yes)); assertThat(google.bought).hasSize(1)
        assertThat(buy(BillingResponseCode.OK, purchase("diary_plus", waiting = true))).isEqualTo(Outcome.Done(Bought.Waiting)); assertThat(buy(BillingResponseCode.USER_CANCELED)).isEqualTo(Outcome.Done(Bought.Cancelled)); assertThat(buy(BillingResponseCode.ITEM_ALREADY_OWNED)).isEqualTo(Outcome.Done(Bought.Yes)); assertThat(buy(BillingResponseCode.NETWORK_ERROR)).isEqualTo(Outcome.Failed(Reason.NoConnection))
    }
    @Test fun `when the window of Google does not open it is said at once`() = runBlocking<Unit> { setUp = { it.products = listOf(forever()); it.opens = BillingResponseCode.DEVELOPER_ERROR }; assertThat(shop.buy(Term.Forever, here)).isEqualTo(Outcome.Failed(Reason.NotAllowed)); assertThat(shop.buy(Term.Month, here)).isEqualTo(Outcome.Failed(Reason.NotAllowed)) }
    @Test fun `news from outside the app are passed on`() = runBlocking<Unit> { shop.offers(); var news = 0; val job = launch(Dispatchers.Unconfined) { shop.changes.first(); news++ }; google.listener.onPurchasesUpdated(result(BillingResponseCode.OK), null); job.join(); assertThat(news).isEqualTo(1) }
    @Test fun `periods in days`() { assertThat(listOf("P1W", "P7D", "P1M", "P1Y", "P1W3D", "").map(::days)).containsExactly(7, 7, 30, 365, 10, 0).inOrder() }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    private fun clientOf(f: FakeClient): BillingClient = object : BillingClient() {
        override fun getConnectionState() = 0
        override fun isReady() = f.ready
        override fun endConnection() = Unit
        override fun isFeatureSupported(p: String) = result(0)
        override fun startConnection(l: BillingClientStateListener) { f.connected++; f.ready = f.connects == 0; l.onBillingSetupFinished(result(f.connects)); l.onBillingServiceDisconnected() }
        override fun launchBillingFlow(a: Activity, p: BillingFlowParams): BillingResult { f.bought += p; return result(f.opens) }
        override fun queryProductDetailsAsync(p: QueryProductDetailsParams, l: ProductDetailsResponseListener) { val type = turn(); l.onProductDetailsResponse(result(f.answers), QueryProductDetailsResult.create(f.products.filter { it.productType == type }, emptyList())) }
        // The shop asks for subscriptions first, and for the rest only when that went well.
        private var first = true
        private fun turn(): String { val type = if (first) "subs" else "inapp"; first = !first || f.answers != 0; return type }
        override fun queryPurchasesAsync(p: QueryPurchasesParams, l: PurchasesResponseListener) { val type = turn(); l.onQueryPurchasesResponse(result(f.answers), f.purchases.filter { it.first == type }.map { it.second }) }
        override fun acknowledgePurchase(p: AcknowledgePurchaseParams, l: AcknowledgePurchaseResponseListener) { f.acknowledged += p.purchaseToken; l.onAcknowledgePurchaseResponse(result(0)) }
        // The rest is not used by the diary.
        override fun getSupportedSubscriptionManagementActions() = error("not used")
        override fun launchSubscriptionManagementActionFlow(a: Activity, p: SubscriptionManagementActionFlowParams, l: SubscriptionManagementActionFlowResponseListener) = error("not used")
        override fun consumeAsync(p: ConsumeParams, l: ConsumeResponseListener) = error("not used")
        override fun showInAppMessages(a: Activity, p: InAppMessageParams, l: InAppMessageResponseListener) = error("not used")
        override fun getBillingConfigAsync(p: GetBillingConfigParams, l: BillingConfigResponseListener) = error("not used")
        override fun isAlternativeBillingOnlyAvailableAsync(l: AlternativeBillingOnlyAvailabilityListener) = error("not used")
        override fun createAlternativeBillingOnlyReportingDetailsAsync(l: AlternativeBillingOnlyReportingDetailsListener) = error("not used")
        override fun showAlternativeBillingOnlyInformationDialog(a: Activity, l: AlternativeBillingOnlyInformationDialogListener) = error("not used")
        override fun isExternalOfferAvailableAsync(l: ExternalOfferAvailabilityListener) = error("not used")
        override fun createExternalOfferReportingDetailsAsync(l: ExternalOfferReportingDetailsListener) = error("not used")
        override fun showExternalOfferInformationDialog(a: Activity, l: ExternalOfferInformationDialogListener) = error("not used")
        override fun isBillingProgramAvailableAsync(i: Int, l: BillingProgramAvailabilityListener) = error("not used")
        override fun createBillingProgramReportingDetailsAsync(p: BillingProgramReportingDetailsParams, l: BillingProgramReportingDetailsListener) = error("not used")
        override fun launchExternalLink(a: Activity, p: LaunchExternalLinkParams, l: LaunchExternalLinkResponseListener) = error("not used")
        override fun showBillingProgramInformationDialog(a: Activity, p: BillingProgramInformationDialogParams, l: BillingProgramInformationDialogListener) = error("not used")
        override fun getBillingChoiceInfoAsync(p: GetBillingChoiceInfoParams, l: BillingChoiceInfoResponseListener) = error("not used")
    }
}
