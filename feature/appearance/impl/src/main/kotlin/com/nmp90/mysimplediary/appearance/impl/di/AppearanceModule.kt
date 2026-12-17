package com.nmp90.mysimplediary.appearance.impl.di

import com.nmp90.mysimplediary.appearance.api.domain.Appearance
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.appearance.api.domain.House
import com.nmp90.mysimplediary.appearance.api.domain.Letters
import com.nmp90.mysimplediary.appearance.api.ui.AppIconKey
import com.nmp90.mysimplediary.appearance.api.ui.BackgroundKey
import com.nmp90.mysimplediary.appearance.api.ui.FontKey
import com.nmp90.mysimplediary.appearance.api.ui.LookKey
import com.nmp90.mysimplediary.appearance.api.ui.PlaceKey
import com.nmp90.mysimplediary.appearance.impl.R
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcons
import com.nmp90.mysimplediary.appearance.impl.ui.AppIconRoute
import com.nmp90.mysimplediary.appearance.impl.ui.BackgroundRoute
import com.nmp90.mysimplediary.appearance.impl.ui.FontRoute
import com.nmp90.mysimplediary.appearance.impl.ui.LookRoute
import com.nmp90.mysimplediary.appearance.impl.ui.PlaceRoute
import com.nmp90.mysimplediary.appearance.impl.ui.placeOf
import com.nmp90.mysimplediary.appearance.impl.ui.title
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.photos.api.ui.AddPhotoKey
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@ContributesTo(AppScope::class) @BindingContainer
object AppearanceModule {
    @Provides @IntoSet fun look(navigator: () -> Navigator): Screen<*> = screen<LookKey> { LookRoute(it.first, onBack = { navigator().back() }, onPlace = { navigator().goTo(PlaceKey) }) }
    @Provides @IntoSet fun place(navigator: () -> Navigator): Screen<*> = screen<PlaceKey> { PlaceRoute({ navigator().back() }, { navigator().goTo(PlusKey(Wanted.Place)) }) }
    @Provides @IntoSet fun background(navigator: () -> Navigator): Screen<*> = screen<BackgroundKey> { BackgroundRoute(it.note, { navigator().back() }, { w -> navigator().goTo(PlusKey(w)) }, { place -> navigator().goTo(AddPhotoKey(place)) }) }
    @Provides @IntoSet fun font(navigator: () -> Navigator): Screen<*> = screen<FontKey> { FontRoute(it.note, { navigator().back() }, { w -> navigator().goTo(PlusKey(w)) }) }
    @Provides @IntoSet fun icon(navigator: () -> Navigator): Screen<*> = screen<AppIconKey> { AppIconRoute({ navigator().back() }, { navigator().goTo(PlusKey(Wanted.AppIcon)) }) }

    @Provides @IntoSet fun theme(appearance: Appearance): SettingsEntry = SettingsEntry("theme", SettingsGroup.HowItLooks, 1, SettingsEntry.Icon.Palette, Words.Res(R.string.look_theme), appearance.look.map(::describe), SettingsEntry.Action.Open(LookKey()))
    @Provides @IntoSet fun house(house: House): SettingsEntry = SettingsEntry("place", SettingsGroup.HowItLooks, 2, SettingsEntry.Icon.Home, Words.Res(R.string.look_place), house.place.map { Words.Res(placeOf(it).title) }, SettingsEntry.Action.Open(PlaceKey))
    @Provides @IntoSet fun letters(letters: Letters): SettingsEntry = SettingsEntry("font", SettingsGroup.HowItLooks, 3, SettingsEntry.Icon.Letter, Words.Res(R.string.font_title), combine(letters.forNewEntries, letters.size) { f, size -> Words.Res(R.string.font_now, listOf(EntryFont.of(f).label, size)) }, SettingsEntry.Action.Open(FontKey()))
    @Provides @IntoSet fun icons(icons: AppIcons, plus: Plus): SettingsEntry = SettingsEntry("icon", SettingsGroup.HowItLooks, 4, SettingsEntry.Icon.Icons, Words.Res(R.string.icon_title), icons.now.map { Words.Res(it.title) }, SettingsEntry.Action.Open(AppIconKey), badge = plus.active.map { if (it) null else Words.Res(R.string.look_plus) })
}

internal fun describe(look: Look): Words {
    val name = Words.Res(when { look.wallpaper -> R.string.look_wallpaper_colors; look.palette == LookPalette.Rose -> R.string.look_rose; else -> R.string.look_sage })
    return Words.Res(when (look.mode) { LookMode.System -> R.string.look_now_system; LookMode.Light -> R.string.look_now_light; LookMode.Dark -> R.string.look_now_dark }, listOf(name))
}
