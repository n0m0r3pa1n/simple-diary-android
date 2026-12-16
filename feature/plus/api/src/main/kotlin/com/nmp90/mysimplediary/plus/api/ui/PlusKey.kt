package com.nmp90.mysimplediary.plus.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Opens Diary Plus because of something in particular, never by itself. */
@Serializable public data class PlusKey(val wanted: Wanted) : NavKey { @Serializable public enum class Wanted { Place, Background, Font, Photos } }
