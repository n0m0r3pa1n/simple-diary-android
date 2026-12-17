package com.nmp90.mysimplediary.reminders.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test

class RemindersScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private var r by mutableStateOf(Reminder()); private val went = ArrayList<String>(); private var more = emptyList<Reminder>(); private var plus = false
    private fun show(allowed: Boolean = true, view: View = View("sage")) = compose.setContent { Dressed(view) { RemindersScreen(RemindersState(listOf(r) + more, allowed, plus), { went += "back" }, { went += "settings" }, { went += "add" }, { went += "remove $it" }) { of, how -> if (of.id == 1) r = how(r) else went += "change ${of.id}" } } }
    private fun icon(name: String) = compose.onNodeWithContentDescription(name)

    @Test fun itIsSwitchedOnAndMoved() { show(); compose.onNodeWithText("Every evening").assertIsOff().performClick().assertIsOn(); repeat(2) { icon("Earlier").performClick() }; icon("Later").performClick(); assertThat(r.run { on to time }).isEqualTo(true to LocalTime(21, 15)) }
    @Test fun midnightIsPassedInBothWays() { r = Reminder(time = LocalTime(23, 50)); show(); icon("Later").performClick(); assertThat(r.time).isEqualTo(LocalTime(0, 5)); icon("Earlier").performClick(); assertThat(r.time).isEqualTo(LocalTime(23, 50)) }
    @Test fun theNameFollowsTheHour() { r = Reminder(time = LocalTime(7, 0)); show(); compose.onNodeWithText("Every morning").assertIsDisplayed(); r = r.copy(time = LocalTime(14, 0)); compose.onNodeWithText("Every afternoon").assertIsDisplayed() }
    @Test fun daysArePressedOnAndOff() { show(); icon("Saturday").assertIsOn().performClick().assertIsOff(); assertThat(r.days).doesNotContain(DayOfWeek.SATURDAY); icon("Saturday").performClick(); assertThat(r.days).hasSize(7) }
    @Test fun skippingCanBeTurnedOff() { show(); compose.onNodeWithText("Skip if I already wrote").performScrollTo().performClick(); assertThat(r.skipWritten).isFalse() }
    @Test fun anExactHourIsSet() { show(); compose.onNodeWithContentDescription("Press to change.", substring = true).performClick(); compose.onNodeWithText("When?").assertIsDisplayed(); compose.onNodeWithText("Set").performClick(); compose.onAllNodesWithText("When?").assertCountEquals(0); assertThat(r.time).isEqualTo(LocalTime(21, 30)) }
    @Test fun whenThePhoneForbidsItTheWayOutIsShown() { r = Reminder(on = true); show(allowed = false); compose.onNodeWithText("Open the phone's settings").performScrollTo().performClick(); assertThat(went).containsExactly("settings") }
    @Test fun anotherIsAddedAndRemoved() { plus = true; more = listOf(Reminder(true, LocalTime(8, 0), id = 2)); show(); compose.onNodeWithText("Every morning").performScrollTo().performClick(); compose.onNodeWithText("Remove this one").performScrollTo().performClick(); compose.onNodeWithText("Add another reminder").performScrollTo().performClick(); assertThat(went).containsExactly("change 2", "remove 2", "add").inOrder(); compose.onAllNodesWithText("PLUS").assertCountEquals(0) }
    @Test fun anotherComesWithPlus() { show(); compose.onNodeWithText("PLUS", useUnmergedTree = true).performScrollTo().assertIsDisplayed() }
    @Test fun canBeUsedByEveryone() { r = Reminder(on = true); show(false, View("bg", language = "bg", letters = 2f)); compose.checkAccessible(minimum = 40f); icon("Неделя").performScrollTo().performClick(); icon("Назад").performClick(); assertThat(went).containsExactly("back") }
}
