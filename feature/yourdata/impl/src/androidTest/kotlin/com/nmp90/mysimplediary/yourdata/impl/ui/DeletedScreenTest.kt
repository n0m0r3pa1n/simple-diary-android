package com.nmp90.mysimplediary.yourdata.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeTrash
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class DeletedScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val notes = FakeNotes(); private val trash = FakeTrash(notes); private var back = 0
    private fun delete(text: String) = runBlocking { trash.delete(notes.save(NoteDraft(text = text))!!) }
    private fun show(view: View = View("sage")) = DeletedViewModel(trash).let { m -> compose.setContent { Dressed(view) { DeletedRoute({ back++ }, m) } } }

    @Test fun anEntryComesBack() { delete("# Списък\nмляко"); show(); compose.onNodeWithText("30 days left").assertIsDisplayed(); compose.onNodeWithText("Restore").performClick(); compose.onNodeWithText("Nothing is deleted.").assertIsDisplayed(); assertThat(notes.all.value).hasSize(1) }
    @Test fun goingForGoodIsAskedTwice() { delete("тайна"); show(); compose.onNodeWithContentDescription("Delete for good").performClick(); compose.onNodeWithText("Keep").performClick(); assertThat(trash.deleted.value).hasSize(1); compose.onNodeWithContentDescription("Delete for good").performClick(); compose.onNodeWithText("Delete for good").performClick(); compose.waitForIdle(); assertThat(trash.deleted.value).isEmpty(); assertThat(notes.all.value).isEmpty(); compose.onAllNodesWithText("тайна").assertCountEquals(0) }
    @Test fun canBeUsedByEveryone() { delete("а"); delete("б"); show(View("bg", language = "bg", letters = 2f)); compose.checkAccessible(); compose.onAllNodesWithContentDescription("Изтрий завинаги").assertCountEquals(2); compose.onNodeWithContentDescription("Назад").performClick(); assertThat(back).isEqualTo(1) }
}
