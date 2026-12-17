package com.nmp90.mysimplediary.calendar.impl.ui

import com.nmp90.mysimplediary.notes.api.FakeMemories
import com.nmp90.mysimplediary.plus.api.FakePlus
import kotlin.time.Instant
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.calendar.api.ui.DayKey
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
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test

private val today = LocalDate(2026, 12, 14)
private val large = View("bg", language = "bg", letters = 2f)

class CalendarScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val went = ArrayList<Any>()
    private fun write(text: String, day: LocalDate, track: Track? = null) = runBlocking { notes.save(NoteDraft(day = day, text = text, track = track)) }
    private fun show(view: View = View("sage"), plus: Boolean = false) { val m = CalendarViewModel(notes, FakeDayFacts(notes), FakeTrackers(), FakePhotos(), FakeMemories(notes), FakePlus(plus), clock); compose.setContent { Dressed(view) { CalendarRoute({ went += it }, { went += it }, { went += it }, { went += "write $it" }, { went += "search" }, { went += "memories $it" }, m) } }; compose.waitForIdle() }
    private fun day(said: String) = compose.onNodeWithContentDescription(said)

    @Test fun aDaySaysHowItWas() { write("а", LocalDate(2026, 12, 13), Track("feeling", 5)); write("б", LocalDate(2026, 12, 13)); show(); day("Sunday, December 13, 2026, Great, 2 entries").performClick().assertIsSelected(); compose.onNodeWithText("Sunday, December 13").performScrollTo().performClick(); compose.onNodeWithText("б").performScrollTo().performClick(); assertThat(went).containsExactly(LocalDate(2026, 12, 13), 2L).inOrder() }
    @Test fun theColorsFollowWhatIsChosen() { write("", LocalDate(2026, 12, 13), Track("sleep", 1)); show(); day("Sunday, December 13, 2026, 1 entry").assertIsDisplayed(); compose.onNodeWithText("Sleep").performClick().assertIsSelected(); day("Sunday, December 13, 2026, Awful, 1 entry").assertIsDisplayed() }
    @Test fun anEmptyDayInvitesToWrite() { show(); day("Tuesday, December 15, 2026").assertIsNotEnabled(); day("Wednesday, December 2, 2026").performClick(); compose.onNodeWithText("Write for this day").performScrollTo().performClick(); assertThat(went).containsExactly("write 2026-12-02") }
    @Test fun thisDayInOtherYearsIsFoundFromHere() { show(); compose.onNodeWithText("On this day").assertDoesNotExist(); write("преди", LocalDate(2025, 12, 14)); compose.waitForIdle(); compose.onNodeWithText("1 entry from other years", useUnmergedTree = true).performScrollTo().assertIsDisplayed(); compose.onNodeWithText("On this day").performClick(); assertThat(went).containsExactly("memories false") }
    @Test fun monthsChange() { show(); day("Later month").assertIsNotEnabled(); day("Earlier month").performClick(); compose.onNodeWithText("November 2026").assertIsDisplayed(); day("Sunday, November 1, 2026").assertIsDisplayed(); day("Later month").performClick(); compose.onNodeWithText("December 2026").assertIsDisplayed(); day("Search entries").performClick(); assertThat(went).containsExactly("search") }
    @Test fun canBeUsedByEveryone() { write("а", LocalDate(2026, 12, 13), Track("feeling", 5)); show(large); compose.checkAccessible(minimum = 40f); compose.onNodeWithContentDescription("Чудесно, 1 запис", substring = true).performScrollTo().performClick().assertIsSelected() }
}

class DayScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val went = ArrayList<Any>()
    private fun write(text: String, day: Int, track: Track? = null, tags: List<String> = emptyList()) = runBlocking { notes.save(NoteDraft(day = LocalDate(2026, 12, day), text = text, track = track, tags = tags)) }
    private fun show(day: Int = 13, view: View = View("sage")) { val key = DayKey(LocalDate(2026, 12, day)); val m = DayViewModel(key, notes, FakeDayFacts(notes), FakeTrackers(), FakePhotos(), clock); compose.setContent { Dressed(view) { DayRoute(key, { went += "back" }, { went += it }, { went += it }, { went += "write $it" }, m) } }; compose.waitForIdle() }

    @Test fun everythingOfADay() { write("сутрин", 13, Track("sleep", 2)); write("вечер", 13, tags = listOf("#walk")); show(); compose.onNodeWithText("Sunday, December 13").assertIsDisplayed(); compose.onNodeWithText("вечер").performClick(); compose.onNodeWithText("#walk").performClick(); compose.onNodeWithText("Add to this day").performClick(); assertThat(went).containsExactly(2L, "#walk", "write 2026-12-13").inOrder() }
    @Test fun oneWalksFromDayToDay() { write("дванайсети", 12); show(); compose.onNodeWithText("Nothing is written for this day. You can still add to it.").assertIsDisplayed(); compose.onNodeWithContentDescription("The day before").performClick(); compose.onNodeWithText("дванайсети").assertIsDisplayed(); repeat(2) { compose.onNodeWithContentDescription("The day after").performClick() }; compose.onNodeWithText("Nothing yet today. One word is enough.").assertIsDisplayed(); compose.onNodeWithContentDescription("The day after").assertIsNotEnabled() }
    @Test fun canBeUsedByEveryone() { write("а", 13, Track("feeling", 5)); show(view = large); compose.checkAccessible(); compose.onNodeWithText("Добави към този ден").performClick(); assertThat(went).hasSize(1) }
}

class OnThisDayScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val notes = FakeNotes(); private val went = ArrayList<Any>()
    private fun show(view: View = View("sage")) { runBlocking { notes.save(NoteDraft(day = LocalDate(2025, 12, 14), text = "сняг", tags = listOf("#walk"))); notes.save(NoteDraft(day = LocalDate(2023, 12, 14), text = "кашони")); notes.save(NoteDraft(day = LocalDate(2023, 3, 1), text = "първи")) }; val m = OnThisDayViewModel(FakeMemories(notes), FakeTrackers(), FakePhotos(), FakeClock()); compose.setContent { Dressed(view) { OnThisDayRoute({ went += "back" }, { went += it }, { went += it }, m) } }; compose.waitForIdle() }
    @Test fun otherYearsAreRead() { show(); compose.onNodeWithText("December 14, in other years").assertIsDisplayed(); compose.onNodeWithText("Last year, 2025").assertIsDisplayed(); compose.onNodeWithText("3 years ago, 2023").assertIsDisplayed(); compose.onNodeWithText("Nothing from 2024. Your first entry is from March 2023.").performScrollTo().assertIsDisplayed(); compose.onNodeWithText("сняг").performClick(); compose.onNodeWithText("#walk").performClick(); assertThat(went).containsExactly(1L, "#walk").inOrder() }
    @Test fun canBeUsedByEveryone() { show(large); compose.checkAccessible(); compose.onNodeWithText("Миналата година, 2025").performScrollTo().assertIsDisplayed(); compose.onNodeWithContentDescription("Назад").performClick(); assertThat(went).containsExactly("back") }
}
