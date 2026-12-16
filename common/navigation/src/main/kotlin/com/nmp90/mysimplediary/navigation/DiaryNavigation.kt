package com.nmp90.mysimplediary.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigation3.ui.NavDisplay
import com.nmp90.mysimplediary.ui.text

/** Draws the screens of [stacks], with the bar at the bottom on the main screens only. */
@Composable fun DiaryNavigation(stacks: BackStacks, modifier: Modifier = Modifier, notices: Notices = remember { Notices() }) {
    val provider = { key: NavKey -> entryOf(stacks.screens.getValue(key::class), key) }
    val bar = stacks.gated == null && stacks.tabs.size > 1 && stacks.tabs.any { it.key == stacks.current }
    Column(modifier) {
        Box(Modifier.weight(1f)) {
            // Every tab keeps its entries while it is out of sight, so its scroll and its view models are still there on return.
            val byTab = stacks.tabs.associate { it.key to rememberDecoratedNavEntries(stacks.stackOf(it.key), listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()), provider) }
            if (stacks.gated != null) NavDisplay(stacks.gateStack, entryProvider = provider, sceneStrategies = listOf(SheetStrategy()), onBack = stacks::back)
            else NavDisplay(stacks.inUse.flatMap(byTab::getValue), sceneStrategies = listOf(SheetStrategy()), onBack = stacks::back)
            NoticeBar(notices, Modifier.align(Alignment.BottomCenter).then(if (bar) Modifier else Modifier.navigationBarsPadding().imePadding()))
        }
        if (bar) TabBar(stacks.tabs, stacks.tab, stacks::openTab)
    }
}

@Suppress("UNCHECKED_CAST")
private fun entryOf(screen: Screen<*>, key: NavKey): NavEntry<NavKey> = NavEntry(key, metadata = if (screen.sheet) mapOf(SHEET to true) else emptyMap()) { (screen as Screen<NavKey>).content(it) }

@Composable internal fun TabBar(tabs: List<Tab>, chosen: NavKey, onChoose: (NavKey) -> Unit) =
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).navigationBarsPadding().heightIn(min = 80.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
        for (t in tabs) {
            val on = t.key == chosen; val ink = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            Column(Modifier.weight(1f).selectable(on, role = Role.Tab) { onChoose(t.key) }.heightIn(min = 64.dp).padding(vertical = 6.dp), Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Box(Modifier.size(64.dp, 32.dp).background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, RoundedCornerShape(16.dp)), Alignment.Center) { Icon(t.icon, null, tint = ink) }
                Text(t.label.text(), color = ink, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
        }
    }

private const val SHEET = "diary.sheet"

private class SheetStrategy : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        val last = entries.lastOrNull()?.takeIf { it.metadata[SHEET] == true } ?: return null
        return SheetScene(last.contentKey, entries.dropLast(1), last, onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private class SheetScene(override val key: Any, override val previousEntries: List<NavEntry<NavKey>>, private val entry: NavEntry<NavKey>, private val onBack: () -> Unit) : OverlayScene<NavKey> {
    override val overlaidEntries = previousEntries
    override val entries = listOf(entry)
    private var state: SheetState? = null
    override val content: @Composable () -> Unit = {
        val s = rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)).also { state = it }
        ModalBottomSheet(onBack, sheetState = s, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) { entry.Content() }
    }
    override suspend fun onRemove() { state?.hide() }
    override fun equals(other: Any?) = other is SheetScene && other.key == key && other.entry == entry && other.previousEntries == previousEntries
    override fun hashCode() = key.hashCode()
}
