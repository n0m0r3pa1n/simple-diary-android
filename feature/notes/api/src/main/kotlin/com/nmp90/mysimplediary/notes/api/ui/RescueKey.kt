package com.nmp90.mysimplediary.notes.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Stands before everything when the diary could not be opened. */
@Serializable public data object RescueKey : NavKey
