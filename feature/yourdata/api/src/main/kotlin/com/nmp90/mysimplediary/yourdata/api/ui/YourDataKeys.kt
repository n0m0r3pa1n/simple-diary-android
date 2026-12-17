package com.nmp90.mysimplediary.yourdata.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Your data": taking the diary out, and what was deleted. */
@Serializable public data object YourDataKey : NavKey

/** "Make a book". */
@Serializable public data object BookKey : NavKey

/** "Privacy in plain words". */
@Serializable public data object PrivacyKey : NavKey

/** "Recently deleted". */
@Serializable public data object DeletedKey : NavKey
