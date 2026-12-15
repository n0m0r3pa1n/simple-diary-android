package com.nmp90.mysimplediary.settings.impl.ui

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry.Action
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import com.nmp90.mysimplediary.settings.impl.domain.SettingsList
import com.nmp90.mysimplediary.settings.impl.domain.entry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val locked = MutableStateFlow(false)
    private val model by lazy { SettingsViewModel(SettingsList(setOf(entry("theme", SettingsGroup.HowItLooks), entry("lock", SettingsGroup.Privacy, action = Action.Switch(locked) { locked.value = it })))) }

    @Test fun `a switch is kept and shown`() = runTest {
        model.groups.test {
            val lock = expectMostRecentItem().getValue(SettingsGroup.Privacy).single(); assertThat(lock.on).isFalse()
            model.switch(lock, true); assertThat(awaitItem().getValue(SettingsGroup.Privacy).single().on).isTrue(); assertThat(locked.value).isTrue()
        }
    }
    @Test fun `a line that opens a screen has nothing to switch`() = runTest { model.groups.test { val theme = expectMostRecentItem().getValue(SettingsGroup.HowItLooks).single(); model.switch(theme, true); expectNoEvents(); assertThat(theme.on).isNull() } }
}
