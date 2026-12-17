package com.nmp90.mysimplediary.app

import android.app.Activity
import android.content.Context
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.billing.Bought
import com.nmp90.mysimplediary.billing.Offer
import com.nmp90.mysimplediary.billing.Purchases
import com.nmp90.mysimplediary.billing.Shop
import com.nmp90.mysimplediary.billing.Term
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * A shop that does as the tests tell it: `--es shop yes|cancel|later` is how the next payment goes, `offline` and `online` are its internet,
 * `owned` is a purchase from another phone that nobody has told this one about, `paid` is when a late payment arrives, and `over` when what was bought ends or is given back. What was bought outlives the app, as with Google.
 */
class TestShop(private val context: Context) : Shop {
    private val book get() = book(context)
    override val changes: Flow<Unit> = news
    private val offline get() = book.getBoolean("offline", false)
    private fun mine() = Purchases(book.getBoolean("subscription", false), book.getBoolean("forever", false), book.getString("waiting", null) != null)

    override suspend fun offers(): Outcome<List<Offer>> = if (offline) Outcome.Failed(Outcome.Reason.NoConnection) else Outcome.Done(listOf(Offer(Term.Month, "€2.99", 2_990_000, "EUR"), Offer(Term.Year, "€19.99", 19_990_000, "EUR", 7), Offer(Term.Forever, "€39.99", 39_990_000, "EUR")))
    override suspend fun purchases(): Outcome<Purchases> = if (offline) Outcome.Failed(Outcome.Reason.NoConnection) else Outcome.Done(mine())
    override suspend fun buy(term: Term, from: Activity): Outcome<Bought> {
        if (offline) return Outcome.Failed(Outcome.Reason.NoConnection); val what = if (term == Term.Forever) "forever" else "subscription"
        return Outcome.Done(when (book.getString("next", "yes")) {
            "cancel" -> Bought.Cancelled
            "later" -> { book.edit().putString("waiting", what).commit(); Bought.Waiting }
            else -> { book.edit().putBoolean(what, true).commit(); Bought.Yes }
        })
    }

    companion object {
        private val news = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
        private fun book(context: Context) = context.getSharedPreferences("e2e-shop", Context.MODE_PRIVATE)
        fun tell(context: Context, what: String) {
            val b = book(context); b.edit().apply { when (what) {
                "offline", "online" -> putBoolean("offline", what == "offline")
                "paid" -> b.getString("waiting", null)?.let { putBoolean(it, true); remove("waiting") }
                "owned" -> putBoolean("subscription", true)
                "over" -> { remove("subscription"); remove("forever"); remove("waiting") }
                else -> putString("next", what)
            } }.commit(); if (what != "owned") news.tryEmit(Unit)
        }
    }
}
