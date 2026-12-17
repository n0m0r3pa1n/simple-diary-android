package com.nmp90.mysimplediary.yourdata.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import com.nmp90.mysimplediary.yourdata.impl.domain.Format
import org.junit.Rule
import org.junit.Test

class YourDataScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private var format by mutableStateOf(Format.Markdown); private var state by mutableStateOf(YourDataState(2, 1)); private val went = ArrayList<String>()
    private fun show(view: View = View("sage")) = compose.setContent { Dressed(view) { YourDataScreen(state, format, { format = it }, { went += "back" }, { went += "export" }, { went += "deleted" }, { went += "backup" }, { went += "bring" }, { went += "book" }) } }

    @Test fun theDiaryIsTakenOutInBothForms() { show(); compose.onNodeWithText("2 entries, and they are all yours").assertIsDisplayed(); compose.onNodeWithText("Opens in any editor.", substring = true).assertIsDisplayed(); compose.onNodeWithText("JSON").performClick(); compose.onNodeWithText("For other programs.", substring = true).assertIsDisplayed(); compose.onNodeWithText("Export 2 entries").performScrollTo().performClick(); compose.onNodeWithText("Recently deleted").performScrollTo().performClick(); assertThat(format).isEqualTo(Format.Json); assertThat(went).containsExactly("export", "deleted").inOrder() }
    @Test fun theBackupIsFoundHereToo() { show(); compose.onNodeWithText("Google Drive backup").performScrollTo().performClick(); compose.onNodeWithText("Bring your diary back").performScrollTo().performClick(); assertThat(went).containsExactly("backup", "bring").inOrder() }
    @Test fun aBookComesWithPlus() { show(); compose.onNodeWithText("PLUS", useUnmergedTree = true).performScrollTo().assertIsDisplayed(); compose.onNodeWithText("Make a book").performClick(); assertThat(went).containsExactly("book"); state = state.copy(plus = true); compose.onAllNodesWithText("PLUS").assertCountEquals(0) }
    @Test fun whileItIsWrittenItCannotBeStartedAgain() { state = state.copy(export = ExportState.Writing(.5f)); show(); compose.onNodeWithText("Export 2 entries").performScrollTo().assertIsNotEnabled(); state = state.copy(export = ExportState.Done); compose.onNodeWithText("Your diary is in the file you chose.").assertIsDisplayed(); state = state.copy(export = ExportState.Failed(Outcome.Reason.NoSpace)); compose.onNodeWithText("There is not enough room there.", substring = true).assertIsDisplayed() }
    @Test fun anEmptyDiaryHasNothingToExport() { state = YourDataState(0, 0); show(); compose.onNodeWithText("Nothing is written yet").assertIsDisplayed(); compose.onAllNodesWithText("Export", substring = true).assertCountEquals(0) }
    @Test fun canBeUsedByEveryone() { show(View("bg", language = "bg", letters = 2f)); compose.checkAccessible(); compose.onNodeWithText("Експортирай 2 записа").performScrollTo().performClick(); assertThat(went).containsExactly("export") }
}

class BookScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private var state by mutableStateOf(BookState(listOf(Which(2026, photos = 2), Which(2025)), Which(2026, photos = 2), pages = 12)); private val went = ArrayList<String>()
    private fun show(view: View = View("sage")) = compose.setContent { Dressed(view) { BookScreen(state, BookWays({ went += "back" }, { went += "${it.year}"; state = state.copy(chosen = it) }, { went += "photos $it" }, { went += "tracked $it" }, { went += "save" }, { went += "stop" })) } }
    @Test fun aBookIsChosenAndMade() { show(); compose.onNodeWithText("Your book, 12 pages").assertIsDisplayed(); compose.onNodeWithText("Which days").performScrollTo().performClick(); compose.onNodeWithText("2025").performClick(); compose.onNodeWithText("Photos").performScrollTo().performClick(); compose.onNodeWithText("What you kept track of").performScrollTo().performClick(); compose.onNodeWithText("Save as PDF").performClick(); assertThat(went).containsExactly("2025", "photos false", "tracked false", "save").inOrder() }
    @Test fun whileItIsMadeItCanOnlyBeStopped() { state = state.copy(export = ExportState.Writing(.5f)); show(); compose.onNodeWithText("Photos").performScrollTo().performClick(); compose.onNodeWithText("Stop").performClick(); assertThat(went).containsExactly("stop"); state = state.copy(export = ExportState.Done); compose.onNodeWithText("Your book is in the file you chose.").performScrollTo().assertIsDisplayed(); state = state.copy(pages = null); compose.onNodeWithText("Save as PDF").assertIsNotEnabled() }
    @Test fun canBeUsedByEveryone() { show(View("bg", language = "bg", letters = 2f)); compose.checkAccessible(); compose.onNodeWithText("Запази като PDF").performClick(); assertThat(went).containsExactly("save") }
}
class BookDaysSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun everyChoiceIsThere() { var chosen: Which? = null; compose.setContent { Dressed(View("bg", language = "bg", letters = 2f)) { BookDaysSheet(BookState(listOf(Which(2026), Which()), Which(2026))) { chosen = it } } }; compose.checkAccessible(); compose.onNodeWithText("Целият дневник").performClick(); assertThat(chosen).isEqualTo(Which()) }
}

class PrivacyScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun itSaysWhatLeavesThePhone() { compose.setContent { Dressed(View("sage")) { PrivacyScreen {} } }; for (t in listOf("The backup in Google Drive", "Your voice, when you tell instead of write", "Buying Diary Plus", "Android's own backup")) compose.onNodeWithText(t).performScrollTo().assertIsDisplayed() }
    @Test fun canBeUsedByEveryone() { var back = 0; compose.setContent { Dressed(View("bg", language = "bg", letters = 2f)) { PrivacyScreen { back++ } } }; compose.checkAccessible(); compose.onNodeWithText("Изтрий всичко").performScrollTo().assertIsDisplayed(); compose.onNodeWithContentDescription("Назад").performClick(); assertThat(back).isEqualTo(1) }
}
