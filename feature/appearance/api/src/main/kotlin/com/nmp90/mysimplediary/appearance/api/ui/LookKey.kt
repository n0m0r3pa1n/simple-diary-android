package com.nmp90.mysimplediary.appearance.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Choose your look". The [first] time it stands before the diary and ends with Continue. */
@Serializable public data class LookKey(val first: Boolean = false) : NavKey
