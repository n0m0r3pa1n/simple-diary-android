package com.nmp90.mysimplediary.yourdata.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Your data": taking the diary out, and what was deleted. */
@Serializable public data object YourDataKey : NavKey

/** "Recently deleted". */
@Serializable public data object DeletedKey : NavKey
