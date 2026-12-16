package com.nmp90.mysimplediary.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.Words
import kotlinx.serialization.Serializable
import org.junit.Assert.assertThrows
import org.junit.Test

@Serializable internal data object Home : NavKey
@Serializable internal data object Month : NavKey
@Serializable internal data class Entry(val id: Long) : NavKey
@Serializable internal data class Pick(val entry: Long) : NavKey
@Serializable internal data object Nowhere : NavKey

internal val testIcon = ImageVector.Builder("t", 24.dp, 24.dp, 24f, 24f).build()
internal val testTabs = listOf(Tab(Month, 2, Words.Plain("Month"), testIcon), Tab(Home, 1, Words.Plain("Home"), testIcon))
internal val testScreens = listOf(screen<Home> { Text("home") }, screen<Month> { Text("month") }, screen<Entry> { Text("entry ${it.id}") }, screen<Pick>(sheet = true) { Text("pick for ${it.entry}") })

class BackStacksTest {
    private val nav = BackStacks(testTabs, testScreens)

    @Test fun `tabs are in their order and the first is open`() { assertThat(nav.tabs.map { it.key }).containsExactly(Home, Month).inOrder(); assertThat(nav.current).isEqualTo(Home); assertThat(nav.canGoBack).isFalse() }
    @Test fun `back from another tab leads to the first`() { nav.openTab(Month); nav.goTo(Entry(1)); nav.back(); assertThat(nav.current).isEqualTo(Month); nav.back(); assertThat(nav.current).isEqualTo(Home); assertThat(nav.canGoBack).isFalse() }
    @Test fun `each tab keeps its own history`() { nav.goTo(Entry(1)); nav.openTab(Month); nav.goTo(Entry(2)); nav.openTab(Home); assertThat(nav.current).isEqualTo(Entry(1)); nav.openTab(Month); assertThat(nav.current).isEqualTo(Entry(2)) }
    @Test fun `pressing the open tab goes to its beginning`() { nav.goTo(Entry(1)); nav.goTo(Entry(2)); nav.openTab(Home); assertThat(nav.current).isEqualTo(Home) }
    @Test fun `going to a tab's address opens the tab`() { nav.goTo(Month); assertThat(nav.tab).isEqualTo(Month); assertThat(nav.stackOf(Home)).containsExactly(Home) }
    @Test fun `a double tap opens once`() { nav.goTo(Entry(1)); nav.goTo(Entry(1)); assertThat(nav.stackOf(Home)).containsExactly(Home, Entry(1)).inOrder() }
    @Test fun `from outside back leads home`() { nav.openTab(Month); nav.goTo(Entry(1)); nav.openFromOutside(Entry(7)); assertThat(nav.current).isEqualTo(Entry(7)); nav.back(); assertThat(nav.current).isEqualTo(Home) }

    @Test fun `the history survives the system closing the app`() {
        nav.goTo(Entry(1)); nav.openTab(Month); nav.goTo(Entry(2)); nav.goTo(Pick(2))
        val later = BackStacks(testTabs, testScreens).apply { restore(nav.save()) }
        assertThat(later.current).isEqualTo(Pick(2)); assertThat(later.stackOf(Home)).containsExactly(Home, Entry(1)).inOrder(); assertThat(later.stackOf(Month)).containsExactly(Month, Entry(2), Pick(2)).inOrder()
    }
    @Test fun `what an update removed is left out of the history`() { nav.goTo(Pick(1)); nav.goTo(Entry(1)); val later = BackStacks(testTabs, testScreens.filter { it.key != Pick::class }).apply { restore(nav.save()) }; assertThat(later.stackOf(Home)).containsExactly(Home) }
    @Test fun `a damaged history starts over`() { nav.restore("{nonsense"); assertThat(nav.current).isEqualTo(Home); nav.restore(BackStacks(testTabs.take(1), testScreens).save()); assertThat(nav.current).isEqualTo(Home) }
    @Test fun `an address can be written and read`() { assertThat(nav.read(nav.write(Entry(4)))).isEqualTo(Entry(4)); assertThat(nav.read("{}")).isNull(); assertThat(nav.read("""{"name":"gone","value":{}}""")).isNull() }
    @Test fun `a gate stands in front of everything`() { nav.hold(Entry(0)); assertThat(nav.current).isEqualTo(Entry(0)); assertThat(nav.canGoBack).isFalse(); nav.release(); assertThat(nav.current).isEqualTo(Home) }

    @Test fun `behind a gate there is a way forward and back, but not past it`() { nav.hold(Entry(0)); nav.goTo(Pick(1)); assertThat(nav.current).isEqualTo(Pick(1)); nav.hold(Entry(0)); assertThat(nav.current).isEqualTo(Pick(1)); nav.back(); nav.back(); assertThat(nav.current).isEqualTo(Entry(0)); nav.goTo(Pick(1)); nav.release(); assertThat(nav.current).isEqualTo(Home) }
    @Test fun `what comes from outside waits behind the gate`() { nav.hold(Entry(0)); nav.openFromOutside(Entry(7)); assertThat(nav.current).isEqualTo(Entry(0)); nav.release(); assertThat(nav.current).isEqualTo(Entry(7)) }
    @Test fun `a forgotten or doubled screen is a mistake we hear about`() {
        assertThrows(IllegalArgumentException::class.java) { nav.goTo(Nowhere) }
        assertThrows(IllegalArgumentException::class.java) { BackStacks(testTabs, testScreens + screen<Home> {}) }
        assertThrows(IllegalArgumentException::class.java) { BackStacks(testTabs + Tab(Nowhere, 3, Words.Plain(""), testIcon), testScreens) }
    }
}
