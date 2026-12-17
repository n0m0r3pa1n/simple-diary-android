package com.nmp90.mysimplediary.ask.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Ask your diary". With a [question] it is asked at once, such as from the search. */
@Serializable public data class AskKey(val question: String? = null) : NavKey

/** "Look back": a day, a week or a month in numbers and a few sentences. */
@Serializable public data object LookBackKey : NavKey
