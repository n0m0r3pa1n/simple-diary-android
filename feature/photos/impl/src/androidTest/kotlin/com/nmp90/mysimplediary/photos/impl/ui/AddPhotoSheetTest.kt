package com.nmp90.mysimplediary.photos.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.Outcome.Reason
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import org.junit.Rule
import org.junit.Test

class AddPhotoSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>()
    private fun show(state: AddPhotoState = AddPhotoState(), canTake: Boolean = true, view: View = View("sage")) = compose.setContent { Dressed(view) { AddPhotoSheet(state, canTake, { went += "take" }, { went += "choose" }) } }

    @Test fun twoWays() { show(); compose.onNodeWithText("Take a photo").performClick(); compose.onNodeWithText("Choose one").performClick(); assertThat(went).containsExactly("take", "choose").inOrder() }
    @Test fun aPhoneWithoutACameraOnlyChooses() { show(canTake = false); compose.onAllNodesWithText("Take a photo").assertCountEquals(0); compose.onNodeWithText("Choose one").assertIsDisplayed() }
    @Test fun whileItIsAddedNothingCanBePressed() { show(AddPhotoState(busy = true)); compose.onAllNodesWithText("Choose one").assertCountEquals(0) }
    @Test fun whatWentWrongIsSaid() { show(AddPhotoState(failed = Reason.Damaged)); compose.onNodeWithText("This photo could not be opened. Try another one.").assertIsDisplayed(); compose.onNodeWithText("Choose one").performClick(); assertThat(went).hasSize(1) }
    @Test fun canBeUsedByEveryone() { show(AddPhotoState(failed = Reason.NoSpace), view = View("bg", language = "bg", letters = 2f)); compose.checkAccessible(); compose.onNodeWithText("Избери").performClick(); assertThat(went).hasSize(1) }
}
