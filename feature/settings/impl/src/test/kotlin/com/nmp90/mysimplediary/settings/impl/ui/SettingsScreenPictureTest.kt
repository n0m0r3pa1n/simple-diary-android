package com.nmp90.mysimplediary.settings.impl.ui

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import com.nmp90.mysimplediary.settings.impl.domain.SettingsLine
import com.nmp90.mysimplediary.settings.impl.domain.entry
import com.nmp90.mysimplediary.testing.PictureTest
import kotlinx.coroutines.flow.flowOf
import org.junit.Test

class SettingsScreenPictureTest : PictureTest() {
    @Test fun settings() = picture("settings") {
        val switch = SettingsEntry.Action.Switch(flowOf(true)) {}
        SettingsScreen(mapOf(SettingsGroup.Offer to listOf(SettingsLine(entry("Diary Plus", SettingsGroup.Offer), Words.Plain("More photos, backup, places and fonts"), null)), SettingsGroup.HowItLooks to listOf(SettingsLine(entry("Theme", SettingsGroup.HowItLooks), Words.Plain("Sage, light or dark with the system"), null), SettingsLine(entry("Къде е къщата", SettingsGroup.HowItLooks, 2), Words.Plain("Тихи хълмове"), null, Words.Plain("PLUS"))), SettingsGroup.Privacy to listOf(SettingsLine(entry("App lock", SettingsGroup.Privacy, action = switch), null, true))), {}, { _, _ -> })
    }
}
