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
    private fun show(view: View = View("sage")) = compose.setContent { Dressed(view) { YourDataScreen(state, format, { format = it }, { went += "back" }, { went += "export" }, { went += "deleted" }, { went += "backup" }, { went += "bring" }) } }

    @Test fun theDiaryIsTakenOutInBothForms() { show(); compose.onNodeWithText("2 entries, and they are all yours").assertIsDisplayed(); compose.onNodeWithText("Opens in any editor.", substring = true).assertIsDisplayed(); compose.onNodeWithText("JSON").performClick(); compose.onNodeWithText("For other programs.", substring = true).assertIsDisplayed(); compose.onNodeWithText("Export 2 entries").performScrollTo().performClick(); compose.onNodeWithText("Recently deleted").performScrollTo().performClick(); assertThat(format).isEqualTo(Format.Json); assertThat(went).containsExactly("export", "deleted").inOrder() }
    @Test fun theBackupIsFoundHereToo() { show(); compose.onNodeWithText("Google Drive backup").performScrollTo().performClick(); compose.onNodeWithText("Bring your diary back").performScrollTo().performClick(); assertThat(went).containsExactly("backup", "bring").inOrder() }
    @Test fun whileItIsWrittenItCannotBeStartedAgain() { state = state.copy(export = ExportState.Writing(.5f)); show(); compose.onNodeWithText("Export 2 entries").performScrollTo().assertIsNotEnabled(); state = state.copy(export = ExportState.Done); compose.onNodeWithText("Your diary is in the file you chose.").assertIsDisplayed(); state = state.copy(export = ExportState.Failed(Outcome.Reason.NoSpace)); compose.onNodeWithText("There is not enough room there.", substring = true).assertIsDisplayed() }
    @Test fun anEmptyDiaryHasNothingToExport() { state = YourDataState(0, 0); show(); compose.onNodeWithText("Nothing is written yet").assertIsDisplayed(); compose.onAllNodesWithText("Export", substring = true).assertCountEquals(0) }
    @Test fun canBeUsedByEveryone() { show(View("bg", language = "bg", letters = 2f)); compose.checkAccessible(); compose.onNodeWithText("Експортирай 2 записа").performScrollTo().performClick(); assertThat(went).containsExactly("export") }
}
