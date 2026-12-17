package com.nmp90.mysimplediary.reminders.impl.di

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import com.nmp90.mysimplediary.reminders.api.ui.RemindersKey
import com.nmp90.mysimplediary.reminders.impl.R
import com.nmp90.mysimplediary.reminders.impl.ui.RemindersRoute
import com.nmp90.mysimplediary.reminders.impl.ui.part
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.map

@ContributesTo(AppScope::class) @BindingContainer
object RemindersModule {
    @Provides @IntoSet fun reminders(navigator: () -> Navigator): Screen<*> = screen<RemindersKey> { RemindersRoute({ navigator().back() }) }
    @Provides @IntoSet fun setting(reminders: Reminders): SettingsEntry = SettingsEntry("reminders", SettingsGroup.YourDay, 2, SettingsEntry.Icon.Bell, Words.Res(R.string.reminders_title),
        reminders.daily.map { r -> if (r.on) Words.Res(R.string.reminders_now, listOf(Words.Res(r.part), Words.Time(r.time))) else Words.Res(R.string.reminders_off) }, SettingsEntry.Action.Open(RemindersKey))
}
