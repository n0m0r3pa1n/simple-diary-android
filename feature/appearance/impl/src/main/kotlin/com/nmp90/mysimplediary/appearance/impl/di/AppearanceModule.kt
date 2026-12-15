package com.nmp90.mysimplediary.appearance.impl.di

import com.nmp90.mysimplediary.appearance.api.domain.Appearance
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.appearance.api.ui.LookKey
import com.nmp90.mysimplediary.appearance.impl.R
import com.nmp90.mysimplediary.appearance.impl.ui.LookRoute
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.map

@ContributesTo(AppScope::class) @BindingContainer
object AppearanceModule {
    @Provides @IntoSet fun look(navigator: () -> Navigator): Screen<*> = screen<LookKey> { LookRoute(it.first, onBack = { navigator().back() }) }

    @Provides @IntoSet fun theme(appearance: Appearance): SettingsEntry = SettingsEntry("theme", SettingsGroup.HowItLooks, 1, SettingsEntry.Icon.Palette, Words.Res(R.string.look_theme), appearance.look.map(::describe), SettingsEntry.Action.Open(LookKey()))
}

internal fun describe(look: Look): Words {
    val name = Words.Res(when { look.wallpaper -> R.string.look_wallpaper_colors; look.palette == LookPalette.Rose -> R.string.look_rose; else -> R.string.look_sage })
    return Words.Res(when (look.mode) { LookMode.System -> R.string.look_now_system; LookMode.Light -> R.string.look_now_light; LookMode.Dark -> R.string.look_now_dark }, listOf(name))
}
