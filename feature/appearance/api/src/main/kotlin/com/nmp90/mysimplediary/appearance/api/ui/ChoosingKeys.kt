package com.nmp90.mysimplediary.appearance.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Where your house is". */
@Serializable public data object PlaceKey : NavKey

/** The backdrop of one entry. It is written straight to the entry, so nothing has to be handed back. */
@Serializable public data class BackgroundKey(val note: Long) : NavKey

/** The font of one entry and the size of all, or, without a [note], the font of the entries to come. */
@Serializable public data class FontKey(val note: Long? = null) : NavKey

/** The icon on the home screen of the phone. */
@Serializable public data object AppIconKey : NavKey
