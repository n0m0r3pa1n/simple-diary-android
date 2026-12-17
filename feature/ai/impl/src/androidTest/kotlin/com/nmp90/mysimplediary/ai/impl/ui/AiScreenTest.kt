package com.nmp90.mysimplediary.ai.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.impl.FakeHelpers
import com.nmp90.mysimplediary.ai.impl.FakeStill
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.HelperState
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import org.junit.Rule
import org.junit.Test

private val large = View("bg", language = "bg", letters = 2f)

class AiScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val helpers = FakeHelpers(); private val went = ArrayList<String>()
    private fun show(view: View = View("sage")) { val m = AiViewModel(helpers, FakePlus(false), FakeStill()) { it.model }; compose.setContent { Dressed(view) { AiRoute({ went += "back" }, { went += "plus" }, { went += "ask" }, m) } } }
    private fun press(name: String) = compose.onNodeWithContentDescription(name).performScrollTo().performClick(); private fun appears(t: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun itIsBroughtAndStopped() { show(); press("Download: Search by meaning"); appears("Waiting for Wi-Fi"); helpers.state(Helper.Meaning).value = HelperState.Coming(.42f); appears("42% of"); press("Stop: Search by meaning"); press("Go on: Search by meaning"); assertThat(helpers.told).containsExactly("bring Meaning", "stop Meaning", "bring Meaning").inOrder() }
    @Test fun whatComesWithPlusLeadsToPlus() { show(); press("Download: Answers and look-backs"); assertThat(went).containsExactly("plus"); assertThat(helpers.told).isEmpty() }
    @Test fun itIsRemovedOnlyAfterAQuestion() { helpers.state(Helper.Meaning).value = HelperState.On; show(); press("Remove: Search by meaning"); compose.onNodeWithText("Keep it").performClick(); compose.waitForIdle(); assertThat(helpers.told).isEmpty(); press("Remove: Search by meaning"); compose.onNodeWithText("Remove it").performClick(); compose.waitForIdle(); assertThat(helpers.told).containsExactly("remove Meaning") }
    @Test fun aPhoneThatCannotSaysWhyAndOneCanStillAsk() { helpers.state(Helper.Meaning).value = HelperState.Unfit(HelperState.Why.Phone); show(); compose.onNodeWithText("This phone does not have enough memory for it. Everything else works without it.").assertIsDisplayed(); compose.onNodeWithText("Ask your diary").performClick(); assertThat(went).containsExactly("ask") }
    @Test fun canBeUsedByEveryone() { show(large); compose.checkAccessible(); press("Изтегли: Търсене по смисъл"); appears("Чака Wi-Fi"); compose.onNodeWithContentDescription("Назад").performClick(); assertThat(went).containsExactly("back") }
}
class RemoveSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun itSaysWhatIsFreed() { val went = ArrayList<String>(); compose.setContent { Dressed(large) { RemoveSheet(HelperLine(Helper.Meaning, HelperState.On, 165_000_000), { went += "yes" }) { went += "no" } } }; compose.checkAccessible(); compose.onNodeWithText("Махни го").performClick(); compose.onNodeWithText("Остави го").performClick(); assertThat(went).containsExactly("yes", "no").inOrder() }
}
