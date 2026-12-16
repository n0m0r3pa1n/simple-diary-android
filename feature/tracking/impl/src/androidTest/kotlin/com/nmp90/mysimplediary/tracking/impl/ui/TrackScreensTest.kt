package com.nmp90.mysimplediary.tracking.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeLetters
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.ui.OwnTrackerKey
import com.nmp90.mysimplediary.tracking.api.ui.TrackKey
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import org.junit.Rule
import org.junit.Test

private val large = View("bg", language = "bg", letters = 2f)
private val sleep = Tracker("sleep", Words.Plain("Sleep"), Words.Plain("How did you sleep?"), "sleepy-dog")

class TrackSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val saved = ArrayList<Pair<Int?, String>>()
    private fun show(view: View = View("sage")) = compose.setContent { Dressed(view) { TrackSheet(sleep, null) { l, w -> saved += l to w } } }

    @Test fun aFaceIsEnough() { show(); compose.onNodeWithText("Save").assertIsNotEnabled(); for (w in listOf("Awful", "Bad", "Okay", "Good", "Great")) compose.onNodeWithText(w).performClick().assertIsSelected(); compose.onNodeWithText("Bad").performClick(); compose.onNodeWithText("Save").performClick(); assertThat(saved).containsExactly(2 to "") }
    @Test fun wordsAreEnough() { show(); compose.onNode(hasSetTextAction()).performTextInput("Станах в три"); compose.onNodeWithText("Save").performClick(); assertThat(saved).containsExactly(null to "Станах в три") }
    @Test fun aFaceIsTakenBack() { show(); compose.onNodeWithText("Good").performClick().performClick().assertIsNotSelected(); compose.onNodeWithText("Save").assertIsNotEnabled() }
    @Test fun turningThePhoneForgetsNothing() { val r = StateRestorationTester(compose); r.setContent { Dressed { TrackSheet(sleep, null) { l, w -> saved += l to w } } }; compose.onNodeWithText("Great").performClick(); compose.onNode(hasSetTextAction()).performTextInput("мм"); r.emulateSavedInstanceStateRestore(); compose.onNodeWithText("Save").performClick(); assertThat(saved).containsExactly(5 to "мм") }
    @Test fun canBeUsedByEveryone() { show(large); compose.checkAccessible(); compose.onNodeWithText("Чудесно").performScrollTo().performClick(); compose.onNodeWithText("Запази").performScrollTo().performClick(); assertThat(saved).containsExactly(5 to "") }
    @Test fun theRealViewModelWritesAnEntry() { val notes = FakeNotes(); var done = 0; val key = TrackKey("sleep"); val model = MarkViewModel(key, "n", FakeTrackers(), notes, FakeLetters(), FakeClock()); compose.setContent { Dressed { TrackRoute(key, { done++ }, "n", model) } }; compose.onNodeWithText("Bad").performClick(); compose.onNodeWithText("Save").performClick(); compose.waitUntil(5_000) { done == 1 }; assertThat(notes.all.value.single().track).isEqualTo(Track("sleep", 2)) }
}

class TrackersScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val opened = ArrayList<String?>(); private var back = 0
    private fun show(trackers: FakeTrackers, view: View = View("sage")) = TrackersViewModel(trackers).let { m -> compose.setContent { Dressed(view) { TrackersRoute({ back++ }, { opened += it }, m) } } }
    private fun ids(t: FakeTrackers) = compose.runOnIdle { t.active.value }

    @Test fun oneIsAddedAndAnotherLetGo() { val t = FakeTrackers(); show(t); compose.onNodeWithText("Calm").performScrollTo().performClick(); compose.onNodeWithContentDescription("Stop tracking Sleep").performScrollTo().performClick(); assertThat(ids(t)).containsExactly("feeling", "food", "calm").inOrder(); compose.onNodeWithText("Sleep").performScrollTo().assertIsDisplayed() }
    @Test fun theSixthIsRefusedWithAReason() { val t = FakeTrackers(5); show(t); compose.onNodeWithText("Calm").performScrollTo().performClick(); compose.onNodeWithText("Five is plenty. Remove one to add another.").assertExists(); compose.onNodeWithText("Make your own").performClick(); assertThat(ids(t)).hasSize(5); assertThat(opened).isEmpty() }
    @Test fun theHandleIsDragged() { val t = FakeTrackers(); show(t); compose.onNodeWithContentDescription("Change the place of Feeling").performTouchInput { down(center); repeat(10) { moveBy(androidx.compose.ui.geometry.Offset(0f, 16f * density)) }; up() }; assertThat(ids(t)).containsExactly("sleep", "food", "feeling").inOrder() }
    @Test fun theScreenReaderMovesToo() { val t = FakeTrackers(); show(t); fun act(of: String, name: String) = compose.runOnIdle { compose.onNodeWithContentDescription("Change the place of $of").fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == name }.action() }
        act("Food", "Move up"); assertThat(ids(t)).containsExactly("feeling", "food", "sleep").inOrder(); act("Feeling", "Move down"); assertThat(ids(t)).containsExactly("food", "feeling", "sleep").inOrder() }
    @Test fun anOwnOneIsOpenedForChange() { val t = FakeTrackers(); kotlinx.coroutines.runBlocking { t.make("Guitar", "sun", 0) }; show(t); compose.onNodeWithText("Guitar").performClick(); compose.onNodeWithText("Make your own").performClick(); assertThat(opened).containsExactly("own-Guitar", null).inOrder() }
    @Test fun withoutAnythingThereIsOnlyWhatToAdd() { show(FakeTrackers(0)); compose.onNodeWithText("Feeling").assertIsDisplayed(); compose.onAllNodesWithText("Stop tracking", substring = true).assertCountEquals(0) }
    @Test fun canBeUsedByEveryone() { show(FakeTrackers(), large); compose.checkAccessible(minimum = 40f); compose.onNodeWithContentDescription("Назад").performClick(); assertThat(back).isEqualTo(1) }
}

class OwnTrackerScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val trackers = FakeTrackers(); private var made = 0
    private fun show(id: String? = null, view: View = View("sage")) { val key = OwnTrackerKey(id); val m = OwnTrackerViewModel(key, trackers); compose.setContent { Dressed(view) { OwnTrackerRoute(key, {}, { made++ }, m) } } }
    private fun pick(name: String) = compose.onNodeWithContentDescription(name).performScrollTo().performClick()

    @Test fun aNameACharacterAndAColor() { show(); compose.onNodeWithText("Give it a name first").assertIsNotEnabled(); compose.onNode(hasSetTextAction()).performTextInput("Guitar"); pick("Butterfly").assertIsSelected(); pick("Color 3").assertIsSelected(); compose.onNodeWithText("Start tracking Guitar").performClick(); compose.waitUntil(5_000) { made == 1 }; assertThat(trackers.active.value.last()).isEqualTo("own-Guitar") }
    @Test fun everyCharacterAndColorIsThere() { show(); for (c in listOf("Cat", "Sleepy dog", "Bowl", "Sun", "Butterfly", "Cloud", "Drop", "Flower pot", "Heart", "Dog")) { pick(c).assertIsSelected(); compose.onNodeWithContentDescription("Color 1").assertIsSelected() }; for (n in 1..5) pick("Color $n").assertIsSelected() }
    @Test fun aNameThatIsTakenIsRefused() { show(); compose.onNode(hasSetTextAction()).performTextInput(" sleep "); compose.onNodeWithText("You have this already.").assertIsDisplayed(); compose.onNodeWithText("Start tracking sleep").assertIsNotEnabled(); compose.onNode(hasSetTextAction()).performTextReplacement("Sleepy"); compose.onNodeWithText("Start tracking Sleepy").assertIsEnabled() }
    @Test fun anEmptyNameIsRefused() { show(); compose.onNode(hasSetTextAction()).performTextInput("   "); compose.onNodeWithText("Give it a name first").assertIsNotEnabled() }
    @Test fun aMadeOneIsChanged() { kotlinx.coroutines.runBlocking { trackers.make("Guitar", "heart", 1) }; show("own-Guitar"); compose.onNodeWithText("Change it").assertIsDisplayed(); compose.onNodeWithContentDescription("Heart").performScrollTo().assertIsSelected(); compose.onNode(hasSetTextAction()).performTextReplacement("Piano"); compose.onNodeWithText("Save").performClick(); compose.waitUntil(5_000) { made == 1 } }
    @Test fun canBeUsedByEveryone() { show(view = large); compose.checkAccessible(); compose.onNode(hasSetTextAction()).performTextInput("Китара"); pick("Котка"); compose.onNodeWithText("Започни да следиш Китара").assertIsDisplayed() }
}
