package com.nmp90.mysimplediary.plus.impl.data

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.billing.Purchases
import com.nmp90.mysimplediary.plus.impl.FakeShop
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
class StoredPlusTest {
    private val shop = FakeShop(); private val preferences = InMemoryPreferences(); private val plus = StoredPlus(shop, preferences)
    @Test fun `without internet what was known still holds`() = runTest {
        assertThat(plus.active.first()).isFalse(); shop.mine = Purchases(subscription = true); plus.look(); assertThat(plus.active.first()).isTrue()
        for (r in listOf(Outcome.Reason.NoConnection, Outcome.Reason.NotAllowed)) { shop.broken = r; assertThat(plus.look()).isEqualTo(Outcome.Failed(r)); assertThat(StoredPlus(shop, preferences).active.first()).isTrue() }
    }
    @Test fun `only a clear no takes it away`() = runTest { shop.mine = Purchases(forever = true); plus.look(); assertThat(plus.active.first()).isTrue(); shop.mine = Purchases(); plus.look(); assertThat(plus.active.first()).isFalse() }
    @Test fun `a payment that has not arrived opens nothing`() = runTest { shop.mine = Purchases(waiting = true); plus.look(); assertThat(plus.active.first()).isFalse(); assertThat(plus.mine.first().waiting).isTrue() }
    @Test fun `the shop is asked at the start, when it has news and every few hours`() = runTest {
        val job = launch { PlusWatch(shop, plus).run() }; runCurrent(); assertThat(plus.active.first()).isFalse()
        shop.mine = Purchases(subscription = true); shop.changes.emit(Unit); runCurrent(); assertThat(plus.active.first()).isTrue()
        shop.mine = Purchases(); advanceTimeBy(7.hours); runCurrent(); assertThat(plus.active.first()).isFalse(); job.cancel()
    }
}
