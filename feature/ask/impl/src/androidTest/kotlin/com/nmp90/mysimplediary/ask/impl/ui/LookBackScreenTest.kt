package com.nmp90.mysimplediary.ask.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.api.FakeTeller
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.insights.api.FakeReviews
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeSearch
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

private val large = View("bg", language = "bg", letters = 2f)

class LookBackScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val notes = FakeNotes(listOf(Note(1, LocalDate(2026, 12, 12), null, "бягах", listOf("#sport"), changed = Instant.fromEpochMilliseconds(0)))); private val went = ArrayList<String>()
    private val reviews = FakeReviews { p, tags -> if (p.from < LocalDate(2026, 12, 1)) null else Review(p, 1, 5, listOf(p.from to 2.0, p.to to 4.0), 1, 2, Words.Plain("${p.span} ${tags.joinToString()}"), listOf(Words.Plain("Едно изречение."))) }
    private fun show(view: View = View("sage")) { val m = LookBackViewModel(reviews, notes, FakeSearch(notes), FakeTrackers(), FakePhotos(), FakeTeller(on = false), FakeClock()); compose.setContent { Dressed(view) { LookBackRoute({ went += "back" }, { went += "open $it" }, { went += "ask" }, m) } } }
    private fun text(t: String) = compose.onNodeWithText(t)
    private fun appears(t: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun dayWeekAndMonth() { show(); appears("Week "); text("бягах").performScrollTo().assertIsDisplayed(); text("Month").performScrollTo().performClick(); appears("Month "); compose.onNodeWithContentDescription("Later").performScrollTo().assertIsNotEnabled(); compose.onNodeWithContentDescription("Earlier").performClick(); appears("Nothing was written then."); compose.onAllNodesWithText("Keep in my diary").assertCountEquals(0) }
    @Test fun onlyOfOneTag() { show(); text("Your whole diary").performClick(); text("#sport").performClick(); appears("Week #sport") }
    @Test fun itIsKeptAsAnEntry() { show(); text("Keep in my diary").performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(went).containsExactly("open 2"); assertThat(notes.all.value.last().text).isEqualTo("# Mon, Dec 7 to Sun, Dec 13\nWeek  Едно изречение.") }
    @Test fun oneGoesOnWithAQuestion() { show(); text("Ask about it").performClick(); assertThat(went).containsExactly("ask") }
    @Test fun anEntryIsOpened() { show(); text("бягах").performScrollTo().performClick(); assertThat(went).containsExactly("open 1") }
    @Test fun canBeUsedByEveryone() { show(large); compose.checkAccessible(); text("Месец").performScrollTo().performClick(); appears("Month "); compose.onNodeWithContentDescription("Назад").performScrollTo().performClick(); assertThat(went).containsExactly("back") }
}
class TagsSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun tagsAreChosen() { val went = ArrayList<String>(); compose.setContent { Dressed(large) { TagsSheet(emptySet(), listOf("#walk"), { went += it }, { went += "whole" }) } }; compose.checkAccessible(); compose.onNodeWithText("#walk").performClick(); compose.onNodeWithText("Целия дневник").performClick(); assertThat(went).containsExactly("#walk", "whole").inOrder() }
}
