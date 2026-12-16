package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeAppearance
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.ui.DiaryLook
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import org.junit.Rule
import org.junit.Test

class LookScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private var look by mutableStateOf(Look())
    private var went = ArrayList<String>()

    private fun show(first: Boolean = true, wallpaper: Boolean = true, view: View = View("sage")) = compose.setContent {
        Dressed(view) { LookScreen(look, Place.Hills, first, wallpaper, LookActions({ look = look.copy(palette = it, wallpaper = false) }, { look = look.copy(mode = it) }, { look = look.copy(wallpaper = it) }, { went += "continue" }, { went += "back" }, { went += "place" })) }
    }
    private fun press(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test fun oneThemeIsChosenAtATime() { show(); compose.onNodeWithText("Sage").assertIsSelected(); press("Rose").assertIsSelected(); compose.onNodeWithText("Sage").assertIsNotSelected(); assertThat(look.palette).isEqualTo(LookPalette.Rose) }
    @Test fun lightDarkOrSystem() { show(); for ((t, m) in listOf("Dark" to LookMode.Dark, "Light" to LookMode.Light, "System" to LookMode.System)) { press(t).assertIsSelected(); assertThat(look.mode).isEqualTo(m) } }
    @Test fun wallpaperReplacesTheTheme() { show(); compose.onNodeWithText("Match my wallpaper").assertIsOff(); press("Match my wallpaper").assertIsOn(); compose.onNodeWithText("Sage").assertIsNotSelected(); press("Sage"); compose.onNodeWithText("Match my wallpaper").assertIsOff() }
    @Test fun wallpaperIsNotOfferedWhereThePhoneCannot() { show(wallpaper = false); compose.onAllNodesWithText("Match my wallpaper").assertCountEquals(0) }
    @Test fun theFirstTimeEndsWithContinue() { show(); compose.onNodeWithText("Continue").performClick(); assertThat(went).containsExactly("continue"); compose.onAllNodesWithText("Continue").assertCountEquals(1) }
    @Test fun fromSettingsThereIsOnlyBack() { show(first = false); compose.onAllNodesWithText("Continue").assertCountEquals(0); compose.onNodeWithContentDescription("Back").performClick(); assertThat(went).containsExactly("back") }
    @Test fun canBeReadAndPressedByEveryone() { show(view = View("bg", DiaryLook(dark = true), "bg", 2f)); compose.checkAccessible(); compose.onNodeWithText("Продължи").performClick(); assertThat(went).containsExactly("continue"); press("Роза").assertIsSelected() }

    @Test fun theRealViewModelKeepsTheChoice() {
        val appearance = FakeAppearance(); val model = LookViewModel(appearance, FakeHouse())
        compose.setContent { Dressed { LookRoute(true, { went += "back" }, { went += "place" }, model) } }
        press("Rose").assertIsSelected(); press("Dark").assertIsSelected(); compose.onNodeWithText("Continue").performClick()
        compose.runOnIdle { assertThat(appearance.look.value).isEqualTo(Look(LookPalette.Rose, LookMode.Dark)); assertThat(appearance.chosen.value).isTrue() }
    }
    @Test fun theHouseCanBeMovedFromHere() { show(); press("Where your house is"); assertThat(went).containsExactly("place") }
}
