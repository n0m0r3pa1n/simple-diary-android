package com.nmp90.mysimplediary.search.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.api.FakeMeaning
import com.nmp90.mysimplediary.ai.api.domain.Near
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeSearch
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.search.api.ui.TagKey
import com.nmp90.mysimplediary.search.impl.data.StoredRecent
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test

private val large = View("bg", language = "bg", letters = 2f)

class SearchScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val recent = StoredRecent(InMemoryPreferences()); private val went = ArrayList<Any>(); private val meaning = FakeMeaning(on = false)
    private fun write(text: String, track: Track? = null, tags: List<String> = emptyList()) = runBlocking { notes.save(NoteDraft(text = text, track = track, tags = tags)) }
    private fun show(view: View = View("sage")) { val m = SearchViewModel(FakeSearch(notes), notes, FakeTrackers(), meaning, recent, clock); compose.setContent { Dressed(view) { SearchRoute(clock::today, { went += "back" }, { went += it }, { went += it }, { went += "ask $it" }, m) } }; compose.waitForIdle() }
    private val field get() = compose.onNode(hasSetTextAction())
    private fun wait(text: String) = compose.waitUntil(5_000) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun aWordIsFoundAndRemembered() { write("разходка в парка"); write("друго"); show(); field.assertIsFocused().performTextInput("парк"); wait("1 entry"); compose.onNodeWithText("разходка в парка").performClick(); compose.waitForIdle(); assertThat(went).containsExactly(1L); assertThat(runBlocking { recent.words.first() }).containsExactly("парк"); compose.onNodeWithContentDescription("Clear").performClick(); compose.onNodeWithText("парк").performClick(); field.assertTextContains("парк"); wait("1 entry") }
    @Test fun whatSoundsLikeItIsFoundWithoutTheWords() {
        write("# Late again\nThe release slipped."); meaning.ready.value = true; meaning.close = listOf(Near(1, .8)); show(); field.performTextInput("worried about work"); wait("These sound like it"); compose.onNodeWithText("No entry uses those exact words.").assertIsDisplayed(); compose.onNodeWithText("Late again").performClick(); compose.waitForIdle(); compose.onNodeWithText("Ask your diary").performScrollTo().performClick(); assertThat(went).containsExactly(1L, "ask worried about work").inOrder()
    }
    @Test fun aFaceFindsItsDays() { write("хубаво", Track("feeling", 5)); write("лошо", Track("feeling", 2)); show(); compose.onNodeWithText("Great").performScrollTo().performClick(); wait("1 entry"); compose.onNodeWithText("хубаво").assertIsDisplayed(); compose.onNodeWithText("Feeling: great").assertIsSelected().performClick(); compose.onNodeWithText("Bad").performClick(); wait("лошо") }
    @Test fun nothingIsFoundAndTheFiltersCanGo() { write("парк"); show(); field.performTextInput("парк"); wait("1 entry"); compose.onNodeWithText("With photos").performScrollTo().performClick(); wait("Nothing was found."); compose.onNodeWithText("Look everywhere").performClick(); wait("1 entry") }
    @Test fun tagsLeadToTheirPagesAndNarrowTheSearch() { write("а", tags = listOf("#walk")); write("аб"); show(); compose.onNodeWithText("#walk").performScrollTo().performClick(); assertThat(went).containsExactly("#walk"); field.performTextInput("а"); wait("2 entries"); compose.onNodeWithText("Tag").performScrollTo().performClick(); compose.onNodeWithText("#walk").performClick(); wait("1 entry") }
    @Test fun theSearchKeyRemembersAndOldSearchesAreForgotten() { show(); field.performTextInput("нещо"); field.performImeAction(); compose.onNodeWithContentDescription("Clear").performClick(); wait("нещо"); compose.onNodeWithText("Forget these searches").performClick(); compose.waitForIdle(); assertThat(compose.onAllNodesWithText("нещо").fetchSemanticsNodes()).isEmpty() }
    @Test fun canBeUsedByEveryone() { write("а", Track("feeling", 5), listOf("#walk")); runBlocking { recent.add("дума") }; show(large); compose.checkAccessible(); field.performTextInput("а"); wait("1 запис"); compose.checkAccessible(minimum = 47f); compose.onNodeWithContentDescription("Назад").performClick(); assertThat(went).containsExactly("back") }
}

class TagScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val went = ArrayList<Any>()
    private fun write(text: String, day: LocalDate, tags: List<String>) = runBlocking { notes.save(NoteDraft(day = day, text = text, tags = tags)) }
    private fun show(tag: String = "#sport", view: View = View("sage")) { val key = TagKey(tag); val m = TagViewModel(key, notes, FakeTrackers(), FakePhotos(), clock); compose.setContent { Dressed(view) { TagRoute(key, { went += "back" }, { went += it }, { went += it }, { went += "write" }, m) } }; compose.waitForIdle() }

    @Test fun everythingWithATag() { write("бягах", LocalDate(2026, 12, 13), listOf("#sport", "@Ana")); write("плувах", LocalDate(2026, 11, 1), listOf("#sport")); write("друго", LocalDate(2026, 12, 13), emptyList()); show(); compose.onNodeWithText("2 entries, 1 of them in December").assertIsDisplayed(); compose.onNodeWithText("Yesterday").assertIsDisplayed(); compose.onNodeWithText("Sunday, November 1").assertIsDisplayed(); compose.onNodeWithText("бягах").performClick(); compose.onNodeWithText("@Ana").performClick(); compose.onNodeWithText("Write in #sport").performClick(); assertThat(went).containsExactly(1L, "@Ana", "write").inOrder() }
    @Test fun aPersonAndAnEmptyPage() { show("@Ana"); compose.onNodeWithText("Nothing is written with @Ana.").assertIsDisplayed(); compose.onNodeWithText("Write about @Ana").assertIsDisplayed() }
    @Test fun canBeUsedByEveryone() { write("бягах", LocalDate(2026, 12, 13), listOf("#sport", "@Ana")); show(view = large); compose.checkAccessible(); compose.onNodeWithText("Пиши в #sport").performClick(); assertThat(went).containsExactly("write") }
}
