package com.nmp90.mysimplediary.billing

import android.app.Activity
import com.nmp90.mysimplediary.base.Outcome
import kotlinx.coroutines.flow.Flow

/** The things for sale, as they are called in the shop. */
data class Goods(val subscription: String, val monthly: String, val yearly: String, val forever: String)

enum class Term { Month, Year, Forever }

/** [price] is written by the shop, in the money of the person. [trialDays] is zero when this person has had a trial already. */
data class Offer(val term: Term, val price: String, val micros: Long, val currency: String, val trialDays: Int = 0)

/** What belongs to the person. [waiting] is for a payment that has not arrived yet, such as cash in a store. */
data class Purchases(val subscription: Boolean = false, val forever: Boolean = false, val waiting: Boolean = false)

enum class Bought { Yes, Waiting, Cancelled }

/** A place to buy from. Google Play in the real app, and one that does as it is told in the end-to-end build. */
interface Shop {
    /** Something may have been bought, paid or given back: look at [purchases] again. */
    val changes: Flow<Unit>
    /** Fails with NoConnection, or with NotAllowed where there is no shop or nothing is for sale. */
    suspend fun offers(): Outcome<List<Offer>>
    suspend fun purchases(): Outcome<Purchases>
    suspend fun buy(term: Term, from: Activity): Outcome<Bought>
}
