package com.nmp90.mysimplediary.dictation.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.dictation.api.ui.DictateKey
import com.nmp90.mysimplediary.dictation.impl.FakeEar
import com.nmp90.mysimplediary.dictation.impl.data.StoredDictation
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.speech.Heard
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private val large = View("bg", language = "bg", letters = 2f)

class DictateScreenTest {
    @Before fun allowed() { val i = InstrumentationRegistry.getInstrumentation(); i.uiAutomation.grantRuntimePermission(i.targetContext.packageName, android.Manifest.permission.RECORD_AUDIO) }
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val ear = FakeEar(); private val notes = FakeNotes(); private val went = ArrayList<String>()
    private fun show(view: View = View("sage")) { val m = DictateViewModel(DictateKey(), "n", "en-US", ear, StoredDictation(InMemoryPreferences()), notes, FakeClock(), CoroutineScope(Dispatchers.Main)); compose.setContent { Dressed(view) { DictateRoute(DictateKey(), { went += "done $it" }, "n", "en-US", m) } } }
    private var state by mutableStateOf(DictateState(LocalDate(2026, 12, 14), Step.Offline, "Казано.", languages = listOf("bg-BG", "en-US"))); private fun fixed(view: View = View("sage")) = compose.setContent { Dressed(view) { DictateScreen(state, DictateActions({ went += "close" }, { went += "allow" }, { went += "listen" }, { went += "pause" }, { went += "done" }, { went += it }, { went += "settings" })) } }
    private fun text(t: String) = compose.onNodeWithText(t)

    @Test fun firstItExplainsThenItListensAndWrites() {
        show(); text("Only the text is kept").assertIsDisplayed(); text("Your phone's service turns speech into text").performScrollTo().assertIsDisplayed(); text("Allow the microphone").performClick(); compose.waitUntil(5_000) { ear.open }; text("Listening").assertIsDisplayed()
        ear.say(Heard.Surely("took the long way home"), Heard.Maybe("then soup")); compose.waitUntil(5_000) { runCatching { text("Took the long way home. Then soup").assertExists() }.isSuccess }; text("Done").performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(went).containsExactly("done 1"); assertThat(notes.all.value.single().text).isEqualTo("Took the long way home. Then soup."); assertThat(ear.open).isFalse()
    }
    @Test fun aMicrophoneThatWasTurnedOffStaysOff() { show(); text("Allow the microphone").performClick(); compose.waitUntil(5_000) { ear.open }; repeat(4) { ear.say(Heard.Ended(Heard.Why.Silence)) }; compose.waitUntil(5_000) { !ear.open }; compose.waitForIdle(); text("Nothing was heard for a while, so the microphone was turned off.").assertIsDisplayed(); assertThat(ear.open).isFalse() }
    @Test fun itPausesAndGoesOn() { show(); text("Allow the microphone").performClick(); compose.waitUntil(5_000) { ear.open }; text("Pause").performClick(); text("What you said so far is saved.").assertIsDisplayed(); assertThat(ear.open).isFalse(); text("Go on").performClick(); compose.waitUntil(5_000) { ear.open } }
    @Test fun typingIsAlwaysPossible() { show(); text("I'd rather type").performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(went).containsExactly("done null") }
    @Test fun eachTroubleHasItsWayOut() { fixed(); text("No internet right now").assertIsDisplayed(); text("Казано.").assertIsDisplayed(); text("Try again").performClick(); text("Keep typing").performClick(); state = state.copy(step = Step.NoMicrophone); text("Open settings").performClick(); assertThat(went).containsExactly("listen", "done", "settings").inOrder() }
    @Test fun theLanguageIsChanged() { fixed(); text("English").performClick(); text("Български").performClick(); assertThat(went).containsExactly("bg-BG") }
    @Test fun canBeUsedByEveryone() { state = state.copy(step = Step.Listening); fixed(large); compose.checkAccessible(); text("Пауза").performClick(); compose.onNodeWithContentDescription("Затвори").performClick(); state = state.copy(step = Step.Intro); compose.checkAccessible(); text("Разреши микрофона").performClick(); assertThat(went).containsExactly("pause", "close", "allow").inOrder() }
}
class LanguagesSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun eachLanguageIsNamedInItsOwnWords() { var picked = ""; compose.setContent { Dressed(large) { LanguagesSheet(DictateState(LocalDate(2026, 12, 14), languages = listOf("bg-BG", "en-US"))) { picked = it } } }; compose.checkAccessible(); compose.onNodeWithText("English").performClick(); assertThat(picked).isEqualTo("en-US") }
}
