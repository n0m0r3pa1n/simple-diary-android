package com.nmp90.mysimplediary.insights.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.insights.api.ui.FindingDaysKey
import com.nmp90.mysimplediary.insights.impl.data.CountedReviews
import com.nmp90.mysimplediary.insights.impl.data.StoredHidden
import com.nmp90.mysimplediary.insights.impl.sixtyDays
import com.nmp90.mysimplediary.navigation.Notices
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeWholeDiary
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import org.junit.Rule
import org.junit.Test

private val large = View("bg", language = "bg", letters = 2f)

class InsightsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>()
    private fun show(plus: Boolean, notes: List<Note> = sixtyDays(), view: View = View("sage")) { val diary = FakeWholeDiary(FakeNotes(notes)); val d = DiaryDispatchers(); val m = InsightsViewModel(diary, FakeTrackers(), StoredHidden(InMemoryPreferences()), CountedReviews(diary, FakeClock(), d), FakePlus(plus), FakeClock(), d); compose.setContent { Dressed(view) { InsightsRoute({ went += "findings" }, { went += "look back" }, { went += "plus" }, m) } }; compose.waitUntil(5_000) { compose.onAllNodes(hasText("60") or hasText("0")).fetchSemanticsNodes().isNotEmpty() } }
    private fun text(t: String) = compose.onNodeWithText(t, substring = true)

    @Test fun theNumbersAreFreeAndTheRestLeadsToPlus() { show(false); compose.onNode(hasText("60") and hasText("days in a row")).assertIsDisplayed(); text("December so far").assertIsDisplayed(); text("You have 55 days to look through.").performScrollTo().assertIsDisplayed(); compose.onAllNodesWithText("Last 30 days").assertCountEquals(0); text("See Diary Plus").performScrollTo().performClick(); assertThat(went).containsExactly("plus") }
    @Test fun withPlusEverythingIsThere() { show(true); compose.onNodeWithContentDescription("26 of 30 days are marked. Mostly good").performScrollTo().assertIsDisplayed(); compose.onNodeWithText("Sleep").performScrollTo().performClick().assertIsSelected(); text("See all").performScrollTo().performClick(); compose.onNodeWithText("Look back", useUnmergedTree = true).performScrollTo().performClick(); assertThat(went).containsExactly("findings", "look back").inOrder() }
    @Test fun anEmptyDiaryIsNotSoldAnything() { show(false, emptyList()); text("Mark how you feel on 10 more days").performScrollTo().assertIsDisplayed(); compose.onAllNodesWithText("See Diary Plus").assertCountEquals(0) }
    @Test fun canBeUsedByEveryone() { show(true, view = large); compose.checkAccessible(); text("Виж всички").performScrollTo().performClick(); assertThat(went).containsExactly("findings") }
}

class FindingsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>(); private val notices = Notices()
    private fun show(view: View = View("sage")) { val m = FindingsViewModel(FakeWholeDiary(FakeNotes(sixtyDays())), StoredHidden(InMemoryPreferences()), FakeClock(), DiaryDispatchers()); compose.setContent { Dressed(view) { FindingsRoute(notices, { went += "back" }, { went += it }, m) } }; compose.waitUntil(5_000) { compose.onAllNodes(hasText("#sport", substring = true)).fetchSemanticsNodes().isNotEmpty() } }
    private fun named(t: String) = compose.onNodeWithContentDescription(t)
    private fun gone(t: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(t)).fetchSemanticsNodes().isEmpty() }

    @Test fun theDaysBehindItAreOpened() { show(); named("See days: You feel lower after a bad night").performScrollTo().performClick(); named("See days: You feel better on days with #sport").performScrollTo().performClick(); assertThat(went).containsExactly("sleep", "tag:#sport").inOrder(); compose.onNodeWithText("Monday is your hardest day").performScrollTo().assertIsDisplayed(); compose.onNode(hasContentDescription("Monday: bad", substring = true)).performScrollTo().assertIsDisplayed() }
    @Test fun oneIsHiddenForGoodAndTakenBack() { show(); named("Hide: You feel better on days with #sport").performScrollTo().performClick(); gone("You feel better on days with #sport"); compose.runOnIdle { notices.current.value!!.onAction() }; compose.waitUntil(5_000) { compose.onAllNodes(hasText("You feel better on days with #sport")).fetchSemanticsNodes().isNotEmpty() } }
    @Test fun canBeUsedByEveryone() { show(large); compose.checkAccessible(); named("Виж дните: След лоша нощ се чувстваш по-зле").performScrollTo().performClick(); assertThat(went).containsExactly("sleep") }
}

class FindingDaysScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<Long>()
    private fun show(view: View = View("sage")) { val key = FindingDaysKey("tag:#sport"); val m = FindingDaysViewModel(key, FakeWholeDiary(FakeNotes(sixtyDays())), FakeTrackers(), FakePhotos(), FakeClock(), DiaryDispatchers()); compose.setContent { Dressed(view) { FindingDaysRoute(key, {}, { went += it }, m) } }; compose.waitUntil(5_000) { compose.onAllNodes(hasText("Morning run")).fetchSemanticsNodes().isNotEmpty() } }
    @Test fun entriesAreReadAndNoCauseIsClaimed() { show(); compose.onNodeWithText("13 of 19 days were great").assertIsDisplayed(); compose.onNodeWithText("It doesn't mean one causes the other.", substring = true).assertIsDisplayed(); compose.onAllNodesWithText("Morning run").assertCountEquals(5).onFirst().performClick(); assertThat(went).hasSize(1); compose.onNodeWithText("See all 19 entries").performClick(); compose.onAllNodesWithText("Morning run").assertCountEquals(19) }
    @Test fun canBeUsedByEveryone() { show(large); compose.checkAccessible(); compose.onNodeWithText("Виж всички 19 записа").performClick(); compose.onAllNodesWithText("Morning run").assertCountEquals(19) }
}
