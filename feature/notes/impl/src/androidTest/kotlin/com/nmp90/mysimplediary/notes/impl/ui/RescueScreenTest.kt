package com.nmp90.mysimplediary.notes.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.impl.data.ChosenFile
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.io.File

class RescueScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private var state by mutableStateOf(RescueState()); private val pressed = ArrayList<String>()
    private fun show(view: View = View("sage")) = compose.setContent { Dressed(view) { RescueScreen(state, { pressed += "again" }, { pressed += "save" }) } }

    @Test fun itCalmsAndOffersBothWaysOut() { show(); compose.onNodeWithText("Your notes are safe").assertIsDisplayed(); compose.onNodeWithText("Try again").performClick(); compose.onNodeWithText("Save my notes as a file").performClick(); assertThat(pressed).containsExactly("again", "save").inOrder() }
    @Test fun whileTryingItCannotBePressedAgain() { state = RescueState(trying = true); show(); compose.onNodeWithText("Trying…").assertIsNotEnabled().performClick(); assertThat(pressed).isEmpty() }
    @Test fun itSaysWhatHappenedWithTheFile() { show(); state = RescueState(saved = RescueState.Saved.Yes); compose.onNodeWithText("Your notes are in the file.").assertExists(); state = RescueState(saved = RescueState.Saved.Failed); compose.onNodeWithText("could not be saved", substring = true).assertExists() }
    @Test fun fullPhoneInBulgarianWithLargeLetters() { state = RescueState(Outcome.Reason.NoSpace); show(View("bg", language = "bg", letters = 2f)); compose.onNodeWithText("няма място", substring = true).assertExists(); compose.onNodeWithText("Запази бележките ми във файл").performScrollTo().performClick(); compose.checkAccessible(); assertThat(pressed).containsExactly("save") }
    @Test fun theFileIsReallyWritten() = runBlocking<Unit> {
        val place = File(compose.activity.cacheDir, "notes.md"); val file = ChosenFile(compose.activity, DiaryDispatchers()); place.writeText("a much longer text that was there before")
        assertThat(file.write("file://${place.path}", "# Ден")).isEqualTo(Outcome.Done(Unit)); assertThat(place.readText()).isEqualTo("# Ден"); assertThat(file.write("content://nobody/here", "x")).isInstanceOf(Outcome.Failed::class.java)
    }
}
