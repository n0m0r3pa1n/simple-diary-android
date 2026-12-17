package com.nmp90.mysimplediary.journal.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.notes.api.FakeDayFacts
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.junit.Rule
import org.junit.Test

class JournalScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val trackers = FakeTrackers(); private val went = ArrayList<Any>(); private val today = LocalDate(2026, 12, 14)
    private fun write(text: String, ago: Int = 0, tags: List<String> = emptyList(), track: Track? = null) = runBlocking { notes.save(NoteDraft(day = today.minus(ago, DateTimeUnit.DAY), text = text, tags = tags, track = track))!! }
    private fun show(view: View = View("sage")) {
        val m = JournalViewModel(notes, FakeDayFacts(notes), trackers, FakeHouse(), FakePhotos(), clock)
        compose.setContent { Dressed(view) { JournalRoute(JournalWays({ went += "write" }, { went += it }, { went += it }, { went += "trackers" }, { went += it }, { went += it }, { went += "search" }, { went += "bring back" }), m) } }; compose.waitForIdle()
    }
    private fun text(t: String) = compose.onNodeWithText(t)

    @Test fun theFirstDayInvites() { show(); text("Your first day here").assertIsDisplayed(); text("One word is enough. Or tap Feeling, Sleep or Food and pick a face.").assertIsDisplayed(); text("What happened today?").performClick(); text("Sleep").performClick(); compose.onNodeWithContentDescription("Choose what you keep track of").performClick(); compose.onNodeWithContentDescription("Search entries").performClick(); assertThat(went).containsExactly("write", "sleep", "trackers", "search").inOrder() }
    @Test fun aDiaryFromAnotherPhoneIsOfferedOnlyAtTheBeginning() { show(); text("I already have a diary in Google Drive").performScrollTo().performClick(); assertThat(went).containsExactly("bring back") }
    @Test fun theDayIsReadAndGrows() { write("сутрин"); show(); text("So far").assertIsDisplayed(); text("сутрин").performClick(); compose.onAllNodesWithText("Your first day here").assertCountEquals(0); write("", track = Track("sleep", 2)); compose.waitUntil(5_000) { compose.onAllNodesWithText("Sleep, bad").fetchSemanticsNodes().isNotEmpty() }; assertThat(went).containsExactly(1L) }
    @Test fun aTagLeadsToItsPage() { write("бягах", tags = listOf("#sport", "@Ana")); show(); text("#sport").performClick(); text("@Ana").performClick(); assertThat(went).containsExactly("#sport", "@Ana").inOrder() }
    @Test fun aDayLeadsToItself() { write("вчера", 1, track = Track("feeling", 5)); show(); text("Yesterday").performClick(); compose.onNodeWithContentDescription("Feeling, great").assertExists(); assertThat(went).containsExactly(LocalDate(2026, 12, 13)) }
    @Test fun farBackThereIsAMonthAndAWayToWrite() {
        for (i in 1..60) write("ден $i", i); show(); compose.onAllNodesWithText("Write").assertCountEquals(0); val list = compose.onNode(hasScrollToIndexAction()); list.performScrollToNode(hasText("ден 40")); compose.waitForIdle()
        text("November").assertIsDisplayed(); text("Write").assertIsDisplayed().performClick(); assertThat(went).containsExactly("write"); list.performScrollToIndex(0); compose.waitForIdle(); compose.onAllNodesWithText("Write").assertCountEquals(0)
    }
    @Test fun whatIsKeptInSightIsAboveTheDay() { val id = write("# Да бягам"); runBlocking { notes.pin(id) }; show(); text("Keep in sight").assertIsDisplayed(); compose.onAllNodesWithText("Да бягам")[0].performClick(); assertThat(went).containsExactly(id) }
    @Test fun withoutTrackersOneWordIsEnough() { runBlocking { for (t in listOf("feeling", "sleep", "food")) trackers.stop(t) }; show(); text("One word is enough.").assertIsDisplayed() }
    @Test fun canBeUsedByEveryone() { write("бягах", tags = listOf("#sport")); write("вчера", 1); show(View("bg", language = "bg", letters = 2f)); compose.checkAccessible(); text("Какво се случи днес?").performClick(); assertThat(went).containsExactly("write") }
}
