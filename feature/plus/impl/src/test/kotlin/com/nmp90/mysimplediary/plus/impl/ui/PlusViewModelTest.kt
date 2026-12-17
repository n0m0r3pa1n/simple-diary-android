package com.nmp90.mysimplediary.plus.impl.ui

import android.app.Activity
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.billing.Bought
import com.nmp90.mysimplediary.billing.Purchases
import com.nmp90.mysimplediary.billing.Term
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.plus.impl.FakeShop
import com.nmp90.mysimplediary.plus.impl.Prices
import com.nmp90.mysimplediary.plus.impl.data.StoredPlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk = [35])
class PlusViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val shop = FakeShop(); private val here by lazy { Robolectric.buildActivity(Activity::class.java).get() }
    private fun open(key: PlusKey = PlusKey()) = PlusViewModel(key, shop, StoredPlus(shop, InMemoryPreferences()))
    private suspend fun PlusViewModel.now() = state.first { it != null }!!

    @Test fun `the year is offered first and any can be chosen`() = runBlocking<Unit> { val m = open(); assertThat(m.now().offers).isEqualTo(Offers.There(Prices)); assertThat(m.now().chosen).isEqualTo(Term.Year); m.choose(Term.Forever); m.buy(here); assertThat(shop.asked).containsExactly(Term.Forever); assertThat(m.now().has).isTrue(); assertThat(m.now().mine.forever).isTrue(); assertThat(m.now().busy).isFalse() }
    @Test fun `when there is no year the first that exists is chosen`() = runBlocking<Unit> { shop.offers = Outcome.Done(Prices.filter { it.term != Term.Year }); assertThat(open().now().chosen).isEqualTo(Term.Month) }
    @Test fun `changing one's mind says nothing and takes nothing`() = runBlocking<Unit> { shop.answer = Outcome.Done(Bought.Cancelled); val m = open(); m.buy(here); m.now().run { assertThat(has).isFalse(); assertThat(said).isNull(); assertThat(busy).isFalse() } }
    @Test fun `a late payment is waited for`() = runBlocking<Unit> { shop.answer = Outcome.Done(Bought.Waiting); val m = open(); m.buy(here); m.now().run { assertThat(has).isFalse(); assertThat(mine.waiting).isTrue() } }
    @Test fun `a failed payment is said`() = runBlocking<Unit> { val m = open(); shop.answer = Outcome.Failed(Outcome.Reason.NoConnection); m.buy(here); assertThat(m.now().said).isEqualTo(Said.NoConnection); shop.answer = Outcome.Failed(Outcome.Reason.NotAllowed); m.buy(here); assertThat(m.now().said).isEqualTo(Said.NoShop) }
    @Test fun `without prices one can try again`() = runBlocking<Unit> { shop.broken = Outcome.Reason.NoConnection; val m = open(); assertThat(m.now().offers).isEqualTo(Offers.None(Outcome.Reason.NoConnection)); shop.broken = null; m.ask(); assertThat(m.now().offers).isEqualTo(Offers.There(Prices)) }
    @Test fun `restoring finds it, or says that there is nothing`() = runBlocking<Unit> { val m = open(PlusKey(restore = true)); assertThat(m.now().said).isEqualTo(Said.NothingToRestore); shop.broken = Outcome.Reason.NoConnection; m.restore(); assertThat(m.now().said).isEqualTo(Said.NoConnection); shop.broken = null; shop.mine = Purchases(subscription = true); m.restore(); m.now().run { assertThat(said).isNull(); assertThat(has).isTrue() } }
}
