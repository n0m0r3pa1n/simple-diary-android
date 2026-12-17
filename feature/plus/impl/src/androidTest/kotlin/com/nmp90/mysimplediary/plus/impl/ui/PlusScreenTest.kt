package com.nmp90.mysimplediary.plus.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.billing.Bought
import com.nmp90.mysimplediary.billing.Purchases
import com.nmp90.mysimplediary.billing.Term
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.plus.impl.FakeShop
import com.nmp90.mysimplediary.plus.impl.data.StoredPlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import org.junit.Rule
import org.junit.Test

class PlusScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val shop = FakeShop(); private var closed = 0
    private fun show(key: PlusKey = PlusKey(), view: View = View("sage")) { val m = PlusViewModel(key, shop, StoredPlus(shop, InMemoryPreferences())); compose.setContent { Dressed(view) { PlusRoute(key, { closed++ }, m) } }; compose.waitForIdle() }
    private fun text(t: String) = compose.onNodeWithText(t, substring = true)
    private fun appears(t: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun itSaysWhatWasTouchedAndWhatItCosts() { show(PlusKey(Wanted.Photos)); appears("€19.99"); text("One photo in each entry is free.").assertIsDisplayed(); text("Yearly · save 44%").performScrollTo().assertIsSelected(); compose.onAllNodesWithText("7 days free, then €19.99 a year", substring = true).assertCountEquals(2); text("€1.67/mo").assertExists() }
    @Test fun itIsBoughtOnceAndIsTheirs() { show(); appears("Lifetime"); text("Lifetime").performScrollTo().performClick(); text("Buy once").performClick(); appears("It is yours."); assertThat(shop.asked).containsExactly(Term.Forever); text("Back to my diary").performClick(); assertThat(closed).isEqualTo(1) }
    @Test fun aLatePaymentIsSaid() { shop.answer = Outcome.Done(Bought.Waiting); show(); appears("Start free trial"); text("Start free trial").performClick(); appears("waiting for your payment"); compose.onAllNodesWithText("Back to my diary").assertCountEquals(0) }
    @Test fun aRefusalChangesNothing() { shop.answer = Outcome.Done(Bought.Cancelled); show(); appears("Start free trial"); text("Start free trial").performClick(); compose.waitForIdle(); text("Start free trial").assertIsDisplayed(); compose.onNodeWithContentDescription("Close").performClick(); assertThat(closed).isEqualTo(1) }
    @Test fun withoutInternetItCanBeTriedAgain() { shop.broken = Outcome.Reason.NoConnection; show(); appears("cannot be reached"); shop.broken = null; text("Try again").performScrollTo().performClick(); appears("Start free trial") }
    @Test fun whatWasBoughtBeforeIsFound() { show(); text("Restore purchase").performClick(); appears("Nothing bought was found"); shop.mine = Purchases(subscription = true); text("Restore purchase").performClick(); appears("It is yours."); text("Manage in Google Play").performScrollTo().assertIsDisplayed() }
    @Test fun canBeUsedByEveryone() { show(PlusKey(Wanted.Font), View("bg", language = "bg", letters = 2f)); appears("Завинаги"); compose.checkAccessible(); text("Завинаги").performScrollTo().performClick(); text("Купи веднъж").performClick(); appears("Твой е.") }
}
