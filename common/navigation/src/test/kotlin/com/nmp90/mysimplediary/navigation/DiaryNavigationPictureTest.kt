package com.nmp90.mysimplediary.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.checkAccessible
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DiaryNavigationPictureTest : PictureTest() {
    private val counting = screen<Month> { Column { var n by rememberSaveable { mutableIntStateOf(0) }; Button({ n++ }) { Text("count $n") } } }
    private val nav = BackStacks(testTabs, testScreens.filter { it.key != Month::class } + counting)

    @Test fun bar() = picture("tab-bar", Views) { TabBar(testTabs.sortedBy { it.position }, Home) {} }

    @Test fun `the bar is only on the main screens`() {
        compose.setContent { Dressed { DiaryNavigation(nav) } }
        compose.onNodeWithText("home").assertIsDisplayed(); compose.checkAccessible()
        compose.runOnIdle { nav.goTo(Entry(5)) }; compose.onNodeWithText("entry 5").assertIsDisplayed(); compose.onAllNodesWithText("Month").assertCountEquals(0)
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }; compose.onNodeWithText("home").assertIsDisplayed()
    }

    @Test fun `a tab is found as it was left`() {
        compose.setContent { Dressed { DiaryNavigation(nav) } }
        compose.onNodeWithText("Month").performClick(); repeat(3) { compose.onNodeWithText("count $it").performClick() }
        compose.onNodeWithText("Home").performClick(); compose.onNodeWithText("home").assertIsDisplayed()
        compose.onNodeWithText("Month").performClick(); compose.onNodeWithText("count 3").assertIsDisplayed()
    }

    @Test fun `a sheet is over its screen and back closes it`() {
        compose.setContent { Dressed { DiaryNavigation(nav) } }
        compose.runOnIdle { nav.goTo(Entry(5)); nav.goTo(Pick(5)) }
        compose.onNodeWithText("pick for 5").assertIsDisplayed(); compose.onNodeWithText("entry 5").assertExists()
        compose.runOnIdle { nav.back() }; compose.waitForIdle(); compose.onAllNodesWithText("pick for 5").assertCountEquals(0); assertThat(nav.current).isEqualTo(Entry(5))
    }

    @Test fun `a notice stays while the screen under it changes and can be undone`() {
        val notices = Notices(); val undone = ArrayList<String>(); compose.setContent { Dressed { DiaryNavigation(nav, notices = notices) } }
        compose.runOnIdle { nav.goTo(Entry(5)); notices.show(Notice(Words.Plain("first"))) }; compose.onNodeWithText("first").assertIsDisplayed()
        compose.runOnIdle { nav.back(); notices.show(Notice(Words.Plain("Deleted"), Words.Plain("Undo")) { undone += "yes" }) }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty() }; compose.onAllNodesWithText("first").assertCountEquals(0); compose.checkAccessible()
        compose.onNodeWithText("Undo").performClick(); compose.waitForIdle(); assertThat(undone).containsExactly("yes"); assertThat(notices.current.value).isNull()
    }

    @Test fun `a gate has no bar and no way back`() {
        nav.hold(Entry(0)); compose.setContent { Dressed { DiaryNavigation(nav) } }
        compose.onNodeWithText("entry 0").assertIsDisplayed(); compose.onAllNodesWithText("Month").assertCountEquals(0)
        compose.runOnIdle { nav.release() }; compose.onNodeWithText("home").assertIsDisplayed()
    }
}
