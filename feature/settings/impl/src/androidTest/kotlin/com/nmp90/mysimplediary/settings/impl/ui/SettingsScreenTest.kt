package com.nmp90.mysimplediary.settings.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.NavKey
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry.Action
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import com.nmp90.mysimplediary.settings.api.ui.SettingsKey
import com.nmp90.mysimplediary.settings.impl.domain.SettingsList
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val lock = MutableStateFlow(false); private val theme = MutableStateFlow<Words?>(Words.Plain("Sage")); private val opened = ArrayList<NavKey>()
    private fun line(id: String, group: SettingsGroup, detail: Flow<Words?>, action: Action) = SettingsEntry(id, group, 1, SettingsEntry.Icon.Palette, Words.Plain(id), detail, action)

    /** The screen with its real view model and lines from two made-up features. */
    private fun show(view: View = View("sage")) {
        val many = (1..8).map { SettingsEntry("more $it", SettingsGroup.About, it, SettingsEntry.Icon.Home, Words.Plain("More $it"), flowOf(null), Action.Open(SettingsKey)) }
        val model = SettingsViewModel(SettingsList(setOf(line("Theme", SettingsGroup.HowItLooks, theme, Action.Open(SettingsKey)), line("App lock", SettingsGroup.Privacy, flowOf(null), Action.Switch(lock) { lock.value = it })) + many))
        compose.setContent { Dressed(view) { SettingsRoute({ opened += it }, model) } }
    }

    @Test fun aLineOpensItsScreen() { show(); compose.onNodeWithText("Theme").performClick(); assertThat(opened).containsExactly(SettingsKey) }
    @Test fun theOfferStandsAboveAndGoesAway() {
        val shown = MutableStateFlow(true); val offer = SettingsEntry("plus", SettingsGroup.Offer, 1, SettingsEntry.Icon.Card, Words.Plain("Diary Plus"), flowOf(Words.Plain("More")), Action.Open(SettingsKey), shown); val model = SettingsViewModel(SettingsList(setOf(offer, SettingsEntry("icon", SettingsGroup.HowItLooks, 1, SettingsEntry.Icon.Icons, Words.Plain("App icon"), flowOf(null), Action.Open(SettingsKey), badge = flowOf(Words.Plain("PLUS"))))))
        compose.setContent { Dressed(View("sage")) { SettingsRoute({ opened += it }, model) } }; compose.onNodeWithText("PLUS", useUnmergedTree = true).assertIsDisplayed(); compose.onNodeWithText("Diary Plus").performClick(); assertThat(opened).hasSize(1); shown.value = false; compose.onNodeWithText("Diary Plus").assertDoesNotExist()
    }
    @Test fun aSwitchIsPressedAsAWholeAndKept() { show(); compose.onNodeWithText("App lock").assertIsOff().performClick().assertIsOn(); compose.runOnIdle { assertThat(lock.value).isTrue() } }
    @Test fun theCurrentChoiceFollowsChanges() { show(); compose.onNodeWithText("Sage", useUnmergedTree = true).assertIsDisplayed(); theme.value = Words.Plain("Rose"); compose.onNodeWithText("Rose", useUnmergedTree = true).assertIsDisplayed() }
    @Test fun theLastLineCanBeReached() { show(View("large", letters = 2f)); compose.onNodeWithText("More 8").performScrollTo().assertIsDisplayed().performClick(); assertThat(opened).hasSize(1) }
    @Test fun groupsSpeakBulgarian() { show(View("bg", language = "bg")); compose.onNodeWithText("Настройки").assertIsDisplayed(); compose.onNodeWithText("Как изглежда").assertIsDisplayed(); compose.onNodeWithText("Поверителност").assertExists(); compose.checkAccessible() }
}
