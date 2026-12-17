package com.nmp90.mysimplediary.ask.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Look back": a day, a week or a month in numbers and a few sentences. */
@Serializable public data object LookBackKey : NavKey
