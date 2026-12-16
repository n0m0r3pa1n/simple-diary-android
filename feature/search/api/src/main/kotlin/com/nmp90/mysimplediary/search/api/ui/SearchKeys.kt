package com.nmp90.mysimplediary.search.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable public data object SearchKey : NavKey

/** Everything with one tag or one person, such as "#sport" or "@Ana". */
@Serializable public data class TagKey(val tag: String) : NavKey
