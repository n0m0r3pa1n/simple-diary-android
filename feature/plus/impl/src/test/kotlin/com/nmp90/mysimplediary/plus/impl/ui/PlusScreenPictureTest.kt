package com.nmp90.mysimplediary.plus.impl.ui

import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.billing.Purchases
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.plus.impl.Prices
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import org.junit.Test

class PlusScreenPictureTest : PictureTest() {
    private val there = PlusState(offers = Offers.There(Prices))
    @Test fun plus() = picture("plus") { PlusScreen(there, null, PlusActions()) }
    @Test fun `because of a photo`() = picture("plus-photos", Views.take(1) + Views.last()) { PlusScreen(there, Wanted.Photos, PlusActions()) }
    @Test fun `without the shop`() = picture("plus-offline", Views.take(1)) { PlusScreen(PlusState(offers = Offers.None(Outcome.Reason.NoConnection)), null, PlusActions()) }
    @Test fun `a payment on its way`() = picture("plus-waiting", Views.take(1)) { PlusScreen(there.copy(mine = Purchases(waiting = true)), null, PlusActions()) }
    @Test fun mine() = picture("plus-mine", listOf(Views[0], Views[2])) { PlusScreen(there.copy(mine = Purchases(subscription = true)), null, PlusActions()) }
}
