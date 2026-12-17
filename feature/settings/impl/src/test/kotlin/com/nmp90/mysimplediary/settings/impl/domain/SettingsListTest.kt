package com.nmp90.mysimplediary.settings.impl.domain

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry.Action
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import com.nmp90.mysimplediary.settings.api.ui.SettingsKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Test

internal fun entry(id: String, group: SettingsGroup, position: Int = 1, detail: String? = null, action: Action = Action.Open(SettingsKey)) = SettingsEntry(id, group, position, SettingsEntry.Icon.Home, Words.Plain(id), flowOf(detail?.let(Words::Plain)), action)

class SettingsListTest {
    @Test fun `lines are in their groups and order, whatever order the features come in`() = runTest {
        val all = listOf(entry("lock", SettingsGroup.Privacy), entry("font", SettingsGroup.HowItLooks, 3), entry("theme", SettingsGroup.HowItLooks, 1, "Sage"))
        for (set in listOf(all.toSet(), all.reversed().toSet())) { val groups = SettingsList(set)().first(); assertThat(groups.keys).containsExactly(SettingsGroup.HowItLooks, SettingsGroup.Privacy).inOrder(); assertThat(groups.getValue(SettingsGroup.HowItLooks).map { it.entry.id }).containsExactly("theme", "font").inOrder(); assertThat(groups.getValue(SettingsGroup.HowItLooks)[0].detail).isEqualTo(Words.Plain("Sage")) }
    }
    @Test fun `a switch shows where it is`() = runTest { val on = MutableStateFlow(false); val list = SettingsList(setOf(entry("lock", SettingsGroup.Privacy, action = Action.Switch(on) { on.value = it }))); assertThat(list().first().values.single().single().on).isFalse(); on.value = true; assertThat(list().first().values.single().single().on).isTrue() }
    @Test fun `a line comes and goes, with its badge`() = runTest { val shown = MutableStateFlow(false); val e = SettingsEntry("plus", SettingsGroup.Offer, 1, SettingsEntry.Icon.Card, Words.Plain("Plus"), flowOf(null), Action.Open(SettingsKey), shown, flowOf(Words.Plain("PLUS"))); val list = SettingsList(setOf(e, entry("a", SettingsGroup.About))); assertThat(list().first().keys).containsExactly(SettingsGroup.About); shown.value = true; assertThat(list().first().getValue(SettingsGroup.Offer).single().badge).isEqualTo(Words.Plain("PLUS")) }
    @Test fun `no features means an empty list`() = runTest { assertThat(SettingsList(emptySet())().first()).isEmpty() }
    @Test fun `two lines cannot share an id`() { assertThrows(IllegalArgumentException::class.java) { SettingsList(setOf(entry("a", SettingsGroup.About), entry("a", SettingsGroup.Privacy))) } }
}
