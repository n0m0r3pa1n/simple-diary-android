package com.nmp90.mysimplediary.appearance.api.domain

import kotlinx.coroutines.flow.Flow

public enum class LookPalette { Sage, Rose }
public enum class LookMode { System, Light, Dark }

/** What the person chose. [wallpaper] takes the colors from the phone instead, where it can. */
public data class Look(val palette: LookPalette = LookPalette.Sage, val mode: LookMode = LookMode.System, val wallpaper: Boolean = false)

public interface Appearance {
    public val look: Flow<Look>
    /** False until the person has seen the choice once: on a new phone and after the update from the old app. */
    public val chosen: Flow<Boolean>
    public suspend fun change(change: (Look) -> Look)
    public suspend fun finishChoosing()
}
