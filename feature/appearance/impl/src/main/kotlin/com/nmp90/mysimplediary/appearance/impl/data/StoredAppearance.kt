package com.nmp90.mysimplediary.appearance.impl.data

import com.nmp90.mysimplediary.appearance.api.domain.Appearance
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Inject @ContributesBinding(AppScope::class)
class StoredAppearance(private val preferences: Preferences) : Appearance {
    override val look: Flow<Look> = combine(preferences.watch(PALETTE), preferences.watch(MODE), preferences.watch(WALLPAPER), ::Look)
    override val chosen: Flow<Boolean> = preferences.watch(CHOSEN)

    // A choice is kept even when the person leaves the screen right after the tap.
    override suspend fun change(change: (Look) -> Look) = withContext(NonCancellable) {
        val now = look.first(); val next = change(now)
        if (next.palette != now.palette) preferences.set(PALETTE, next.palette)
        if (next.mode != now.mode) preferences.set(MODE, next.mode)
        if (next.wallpaper != now.wallpaper) preferences.set(WALLPAPER, next.wallpaper)
    }

    override suspend fun finishChoosing() = withContext(NonCancellable) { preferences.set(CHOSEN, true) }

    // The words on the right stay on people's phones, so they are written out and never follow a rename.
    internal companion object {
        val PALETTE = Preference.choice("look.palette", LookPalette.Sage, LookPalette.entries) { when (it) { LookPalette.Sage -> "sage"; LookPalette.Rose -> "rose" } }
        val MODE = Preference.choice("look.mode", LookMode.System, LookMode.entries) { when (it) { LookMode.System -> "system"; LookMode.Light -> "light"; LookMode.Dark -> "dark" } }
        val WALLPAPER = Preference.switch("look.wallpaper", false)
        val CHOSEN = Preference.switch("look.chosen", false)
    }
}
