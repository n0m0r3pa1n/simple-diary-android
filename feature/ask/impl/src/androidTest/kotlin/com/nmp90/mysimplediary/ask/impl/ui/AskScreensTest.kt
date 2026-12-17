package com.nmp90.mysimplediary.ask.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.api.FakeMeaning
import com.nmp90.mysimplediary.ai.api.FakeTeller
import com.nmp90.mysimplediary.ask.api.ui.AskKey
import com.nmp90.mysimplediary.ask.impl.domain.Asking
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.insights.api.FakeReviews
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeSearch
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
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

abstract class AskingTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    protected val notes = FakeNotes(listOf(Note(1, LocalDate(2026, 12, 8), null, "Soup with Ana", listOf("@Ana"), Track("feeling", 5), changed = Instant.fromEpochMilliseconds(0)), Note(2, LocalDate(2026, 12, 10), null, "The release slipped", listOf("#work"), changed = Instant.fromEpochMilliseconds(0)))); protected val went = ArrayList<String>(); protected val teller = FakeTeller(on = false); protected val meaning = FakeMeaning(on = false)
    private val reviews = FakeReviews { p, _ -> Review(p, 2, 5, listOf(p.from to 2.0, p.to to 4.0), 1, 2, Words.Plain("Good on 1 of 2 days."), listOf(Words.Plain("A sentence."))) }
    protected fun show(key: AskKey = AskKey(), view: View = View("sage")) { val m = AskViewModel(key, Asking(notes, FakeSearch(notes), reviews, meaning), teller, meaning, notes, FakeTrackers(), FakePhotos(), FakeClock()); compose.setContent { Dressed(view) { AskRoute(key, { went += "back" }, { went += "open $it" }, { went += "offer" }, m) } } }
    protected fun text(t: String) = compose.onNodeWithText(t); protected fun appears(t: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty() }
    protected val field get() = compose.onNode(hasSetTextAction())
}
class AskScreenTest : AskingTest() {
    @Test fun aQuestionFromTheWallIsAsked() { show(); text("When was I last really happy?").performScrollTo().performClick(); appears("That was on"); text("Soup with Ana").performScrollTo().assertIsDisplayed() }
    @Test fun oneAsksInOnesOwnWords() { show(); field.performTextInput("release"); field.performImeAction(); appears("These entries are about it."); text("The release slipped").performScrollTo().performClick(); assertThat(went).containsExactly("open 2") }
    @Test fun findingByMeaningIsOffered() { show(); text("Find by meaning too").performScrollTo().performClick(); assertThat(went).containsExactly("offer") }
    @Test fun canBeUsedByEveryone() { show(view = large); compose.checkAccessible(); text("Обобщи седмицата ми").performScrollTo().performClick(); appears("Good on 1 of 2 days."); compose.onNodeWithContentDescription("Назад").performClick(); appears("Какво правих с Ana?"); compose.onNodeWithContentDescription("Назад").performClick(); assertThat(went).containsExactly("back") }
}
class AnswerScreenTest : AskingTest() {
    @Test fun theAnswerIsWrittenAndKept() { teller.ready.value = true; show(AskKey("last week")); appears("It started heavy and got lighter."); text("From your entries, written by AI on this phone. It can be wrong.").performScrollTo().assertIsDisplayed(); text("Keep in my diary").performScrollTo().performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(notes.all.value.last().text).isEqualTo("# last week\nIt started heavy and got lighter.") }
    @Test fun onlyOfOneTag() { show(AskKey("last week")); appears("Good on 1 of 2 days."); text("Your whole diary").performScrollTo().performClick(); text("#work").performClick(); compose.onNodeWithText("Only #work", useUnmergedTree = true).assertExists(); compose.waitUntil(5_000) { compose.onAllNodes(hasText("Soup with Ana")).fetchSemanticsNodes().isEmpty() } }
    @Test fun nothingIsMadeUp() { teller.ready.value = true; show(AskKey("dragons")); appears("I can't find this in your entries."); assertThat(teller.given).isEmpty(); compose.onNodeWithContentDescription("Back").performClick(); assertThat(went).containsExactly("back") }
    @Test fun whatWasCutOffIsAskedAgain() { teller.ready.value = true; teller.ends = false; show(AskKey("last week")); appears("The answer was interrupted."); teller.ends = true; text("Ask again").performScrollTo().performClick(); appears("Keep in my diary") }
    @Test fun canBeUsedByEveryone() { show(AskKey("миналата седмица"), large); appears("Good on 1 of 2 days."); compose.checkAccessible(); text("Soup with Ana").performScrollTo().performClick(); assertThat(went).containsExactly("open 1") }
}
