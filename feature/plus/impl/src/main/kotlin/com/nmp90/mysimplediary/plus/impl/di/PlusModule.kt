package com.nmp90.mysimplediary.plus.impl.di

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.plus.impl.R
import com.nmp90.mysimplediary.plus.impl.ui.PlusRoute
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@ContributesTo(AppScope::class) @BindingContainer
object PlusModule {
    @Provides @IntoSet fun plus(navigator: () -> Navigator): Screen<*> = screen<PlusKey> { PlusRoute(it, { navigator().back() }) }
    @Provides @IntoSet fun banner(plus: Plus): SettingsEntry = SettingsEntry("plus", SettingsGroup.Offer, 1, SettingsEntry.Icon.Card, Words.Res(R.string.plus_name), flowOf(Words.Res(R.string.plus_banner)), SettingsEntry.Action.Open(PlusKey()), shown = plus.active.map { !it })
    @Provides @IntoSet fun mine(plus: Plus): SettingsEntry = SettingsEntry("plus.mine", SettingsGroup.About, 1, SettingsEntry.Icon.Card, Words.Res(R.string.plus_name), flowOf(Words.Res(R.string.plus_mine_short)), SettingsEntry.Action.Open(PlusKey()), shown = plus.active)
    @Provides @IntoSet fun restore(plus: Plus): SettingsEntry = SettingsEntry("plus.restore", SettingsGroup.About, 1, SettingsEntry.Icon.Card, Words.Res(R.string.plus_restore), flowOf(Words.Res(R.string.plus_restore_detail)), SettingsEntry.Action.Open(PlusKey(restore = true)), shown = plus.active.map { !it })
}
