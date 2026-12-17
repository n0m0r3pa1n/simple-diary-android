package com.nmp90.mysimplediary.plus.impl.data

import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.billing.Purchases
import com.nmp90.mysimplediary.billing.Shop
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.plus.impl.domain.Rights
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.hours

/** Remembers what the shop said last. Without internet, or without the shop, that still holds: only a clear "no" from the shop takes Plus away. */
@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class, binding<Plus>()) @ContributesBinding(AppScope::class, binding<Rights>())
class StoredPlus(private val shop: Shop, private val preferences: Preferences) : Plus, Rights {
    override val mine: Flow<Purchases> = combine(preferences.watch(SUBSCRIPTION), preferences.watch(FOREVER), preferences.watch(WAITING)) { s, f, w -> Purchases(s, f, w) }.distinctUntilChanged()
    override val active: Flow<Boolean> = mine.map { it.subscription || it.forever }.distinctUntilChanged()

    override suspend fun look(): Outcome<Purchases> = shop.purchases().also { said -> if (said is Outcome.Done) withContext(NonCancellable) { said.value.run { preferences.set(SUBSCRIPTION, subscription); preferences.set(FOREVER, forever); preferences.set(WAITING, waiting) } } }

    private companion object { val SUBSCRIPTION = Preference.switch("plus.subscription", false); val FOREVER = Preference.switch("plus.forever", false); val WAITING = Preference.switch("plus.waiting", false) }
}

/** Asks the shop when the diary opens, when the shop has news, and a few times a day while the app stays open. */
@Inject @ContributesIntoSet(AppScope::class)
class PlusWatch(private val shop: Shop, private val plus: Rights) : StartTask {
    override suspend fun run() { while (true) { plus.look(); withTimeoutOrNull(6.hours) { shop.changes.collect { plus.look() } } } }
}
