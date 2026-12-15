package com.nmp90.mysimplediary.settings.impl.di

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.Tab
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.settings.api.ui.SettingsKey
import com.nmp90.mysimplediary.settings.impl.R
import com.nmp90.mysimplediary.settings.impl.ui.SettingsRoute
import com.nmp90.mysimplediary.ui.DiaryIcons
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object SettingsModule {
    @Provides @IntoSet fun tab(): Tab = Tab(SettingsKey, 4, Words.Res(R.string.settings_title), DiaryIcons.Settings)
    @Provides @IntoSet fun settings(navigator: () -> Navigator): Screen<*> = screen<SettingsKey> { SettingsRoute(onOpen = { navigator().goTo(it) }) }
}
