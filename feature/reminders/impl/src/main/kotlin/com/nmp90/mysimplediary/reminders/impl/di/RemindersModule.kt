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
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.map

@ContributesTo(AppScope::class) @BindingContainer
object RemindersModule {
    @Provides @IntoSet fun reminders(navigator: () -> Navigator): Screen<*> = screen<RemindersKey> { RemindersRoute({ navigator().back() }, { navigator().goTo(PlusKey(PlusKey.Wanted.Reminders)) }) }
    @Provides @IntoSet fun setting(reminders: Reminders): SettingsEntry = SettingsEntry("reminders", SettingsGroup.YourDay, 2, SettingsEntry.Icon.Bell, Words.Res(R.string.reminders_title),
        reminders.all.map { all -> all.filter { it.on }.sortedBy { it.time }.let { on -> if (on.isEmpty()) Words.Res(R.string.reminders_off) else if (on.size == 1) on.single().let { Words.Res(R.string.reminders_now, listOf(Words.Res(it.part), Words.Time(it.time))) } else Words.Together(on.map { Words.Time(it.time) }) } }, SettingsEntry.Action.Open(RemindersKey))
}
