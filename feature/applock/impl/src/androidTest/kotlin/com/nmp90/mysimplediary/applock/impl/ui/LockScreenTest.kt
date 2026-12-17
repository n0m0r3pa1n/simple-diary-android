package com.nmp90.mysimplediary.applock.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.applock.impl.data.StoredLock
import com.nmp90.mysimplediary.applock.impl.domain.Guard
import com.nmp90.mysimplediary.applock.impl.domain.PhoneLock
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.hours

class LockScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>()
    @Test fun itAsksAgainAndSaysWhatWentWrong() { compose.setContent { Dressed { LockScreen("hills", "Too many attempts", { went += "ask" }, null) } }; compose.onNodeWithText("Welcome home").assertIsDisplayed(); compose.onNodeWithText("Too many attempts").performScrollTo().assertIsDisplayed(); compose.onNodeWithContentDescription("Unlock").performClick(); compose.onAllNodesWithText("Not now").assertCountEquals(0); assertThat(went).containsExactly("ask") }
    @Test fun switchingItOnCanBeGivenUp() { compose.setContent { Dressed { LockScreen("hills", null, {}, { went += "give up" }) } }; compose.onNodeWithText("First show that it is you").assertExists(); compose.onNodeWithText("Not now").performScrollTo().performClick(); assertThat(went).containsExactly("give up") }
    @Test fun canBeUsedByEveryone() { compose.setContent { Dressed(View("bg", language = "bg", letters = 2f)) { LockScreen("winter", null, { went += "ask" }, {}) } }; compose.checkAccessible(); compose.onNodeWithContentDescription("Отключи").performScrollTo().performClick(); assertThat(went).hasSize(1) }

    /** The phone's own window that asks is tested end to end; here it is what the cover lets through. */
    @Test fun behindAClosedDoorThereIsNothing() {
        val clock = FakeClock(); val choice = StoredLock(InMemoryPreferences()); val guard = Guard(choice, object : PhoneLock { override val there = true }, clock); val cover = LockCover(guard, choice, FakeHouse())
        compose.setContent { Dressed { cover.Over { Text("my secrets") } } }; compose.onNodeWithText("my secrets").assertIsDisplayed()
        runBlocking { guard.opened(); choice.set(true) }; compose.onNodeWithText("my secrets").assertIsDisplayed()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED); clock.advance(1.hours); compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED); compose.waitForIdle(); compose.onAllNodesWithText("my secrets").assertCountEquals(0); compose.onNodeWithText("Welcome home").assertExists()
        runBlocking { guard.opened() }; compose.waitForIdle(); compose.onNodeWithText("my secrets").assertExists()
    }
}
