package com.nmp90.mysimplediary.backup.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.backup.impl.Eight
import com.nmp90.mysimplediary.backup.impl.FakeBackup
import com.nmp90.mysimplediary.backup.impl.FakeDrive
import com.nmp90.mysimplediary.backup.impl.Three
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Outcome.Reason
import com.nmp90.mysimplediary.drive.Door
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test

private val large = View("bg", language = "bg", letters = 2f)

class BackupScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val drive = FakeDrive(); private val went = ArrayList<String>()
    private fun show(b: FakeBackup, plus: Boolean = true, view: View = View("sage")) { val m = BackupViewModel(b, drive, FakePlus(plus), FakeClock(), CoroutineScope(Dispatchers.Main)); compose.setContent { Dressed(view) { BackupRoute({ went += "back" }, { went += "restore" }, { went += "plus" }, m) } } }
    private fun text(t: String) = compose.onNodeWithText(t)
    private fun appears(t: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty() }
    private fun fields() = compose.onAllNodes(hasSetTextAction())

    @Test fun itIsTurnedOnOnlyWithTheWordsSaved() {
        val b = FakeBackup(); show(b); text("Continue").assertIsNotEnabled(); fields().onFirst().performTextInput("a long one"); fields().onLast().performTextInput("a long two"); appears("The two are not the same."); text("Continue").assertIsNotEnabled(); fields().onLast().performScrollTo(); compose.onAllNodesWithText("Show").onLast().performClick()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed(); b.did.clear()
    }
    @Test fun passwordWordsAndOn() { val b = FakeBackup(); show(b); fields().onFirst().performTextInput("a long one"); fields().onLast().performTextInput("a long one"); text("Continue").assertIsEnabled().performClick(); appears("Keep these eight words safe"); for (w in Eight) text(w).assertExists(); text("Turn on the backup").assertIsNotEnabled(); text("I have saved them").performScrollTo().performClick(); text("Turn on the backup").performClick(); appears("Your diary is safe"); assertThat(b.did).containsExactly("on a long one") }
    @Test fun copiesFromAnotherPhoneAreOffered() { val b = FakeBackup(there = Three); show(b); fields().onFirst().performTextInput("a long one"); fields().onLast().performTextInput("a long one"); text("Continue").performClick(); appears("We found your diary"); text("Start over and delete those copies").performClick(); text("Cancel").performClick(); text("Bring your diary back").performClick(); assertThat(went).containsExactly("restore"); text("Start over and delete those copies").performClick(); text("Delete").performClick(); appears("Keep these eight words safe") }
    @Test fun aClosedDoorIsSaid() { drive.door = Door.Closed(Reason.NotAllowed); show(FakeBackup()); fields().onFirst().performTextInput("a long one"); fields().onLast().performTextInput("a long one"); text("Continue").performClick(); appears("Google Drive did not let the diary in.") }
    @Test fun aBrokenConnectionSaysTheLastCopyAndIsMended() { val b = FakeBackup(on = true); b.trouble = Reason.NotAllowed; b.state.value = b.state.value.copy(problem = Reason.NotAllowed); show(b); text("The connection is broken").assertIsDisplayed(); compose.onNodeWithText("The last one:", substring = true).assertIsDisplayed(); b.trouble = null; text("Connect again").performClick(); appears("Your diary is safe") }
    @Test fun itIsRunFromItsPage() { val b = FakeBackup(on = true, there = Three); show(b); text("Back up now").performClick(); compose.waitUntil(5_000) { "now" in b.did }; text("Only on Wi-Fi").performScrollTo().performClick(); compose.waitUntil(5_000) { "wifi false" in b.did }; text("Earlier copies").performScrollTo().performClick(); appears("213 entries"); compose.onNodeWithText("213 entries", substring = true).performClick(); text("Bring back from this copy").performClick(); appears("Done."); compose.onNodeWithContentDescription("Back").performClick(); text("Your diary is safe").assertIsDisplayed() }
    @Test fun thePasswordIsChangedAndTheWordsAreSeen() { val b = FakeBackup(on = true); show(b); text("Password and spare words").performScrollTo().performClick(); text("harbor").assertIsDisplayed(); text("New password").performScrollTo().performClick(); fields().onFirst().performTextInput("another one"); fields().onLast().performTextInput("another one"); text("Change the password").performClick(); appears("The old one does not open the backup any more."); assertThat(b.did).containsExactly("change another one null") }
    @Test fun turningOffAsksFirst() { val b = FakeBackup(on = true); show(b); text("Turn off and delete the copies").performScrollTo().performClick(); text("Cancel").performClick(); assertThat(b.did).isEmpty(); text("Turn off and delete the copies").performClick(); text("Delete").performClick(); appears("Choose a password for your backup"); assertThat(b.did).containsExactly("off") }
    @Test fun withoutPlusTheWayBackIsStillOpen() { show(FakeBackup(), plus = false); text("See Diary Plus").performClick(); text("Bring back a diary I already have").performClick(); assertThat(went).containsExactly("plus", "restore").inOrder() }
    @Test fun canBeUsedByEveryone() { val b = FakeBackup(on = true); show(b, view = large); compose.checkAccessible(); text("Парола и резервни думи").performScrollTo().performClick(); compose.checkAccessible(); text("Нови резервни думи").performScrollTo().performClick(); text("Запазих ги").performScrollTo().performClick(); text("Използвай тези занапред").performClick(); compose.waitUntil(5_000) { b.did.isNotEmpty() }; assertThat(b.did).containsExactly("change null 8") }
}

class RestoreScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>(); private val b = FakeBackup(there = Three)
    private fun show(view: View = View("sage")) { val m = RestoreViewModel(b, FakeDrive(), FakeClock()); compose.setContent { Dressed(view) { RestoreRoute({ went += "back" }, { went += "open" }, m) } } }
    private fun text(t: String) = compose.onNodeWithText(t)
    private fun appears(t: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun aWrongPasswordAndThenTheWords() {
        show(); text("Look in Google Drive").performClick(); appears("We found your diary"); text("Bring it back").assertIsNotEnabled(); compose.onNode(hasSetTextAction()).performScrollTo().performTextInput("not this one"); text("Bring it back").performClick(); appears("This password does not open it.")
        text("Use the eight words instead").performScrollTo().performClick(); compose.onNode(hasSetTextAction()).performTextInput(Eight.joinToString(" ")); text("Bring it back").performClick(); appears("214 entries were added"); text("Open my diary").performClick(); assertThat(went).containsExactly("open")
    }
    @Test fun anotherAccountMayHaveIt() { b.there = emptyList(); show(); text("Look in Google Drive").performClick(); appears("There is no backup here"); text("Look in Google Drive").assertIsEnabled() }
    @Test fun withoutInternetItIsSaid() { b.trouble = Reason.NoConnection; show(); text("Look in Google Drive").performClick(); appears("There is no connection to Google Drive.") }
    @Test fun canBeUsedByEveryone() { show(large); compose.checkAccessible(); text("Потърси в Google Drive").performClick(); appears("Намерихме дневника ти"); compose.checkAccessible(); compose.onNode(hasSetTextAction()).performScrollTo().performTextInput("правилна парола"); text("Върни го").performClick(); appears("214 записа са добавени") }
}
