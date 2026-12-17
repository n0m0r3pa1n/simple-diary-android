package com.nmp90.mysimplediary.base

import kotlinx.datetime.LocalTime

/** Text that will be shown later, when the language is known. [Res] names a string resource of the module that made it. */
sealed interface Words {
    data class Res(val id: Int, val args: List<Any> = emptyList()) : Words
    data class Plain(val text: String) : Words
    /** An hour, as the phone shows hours. */
    data class Time(val time: LocalTime) : Words
    /** Several, one after another with commas. */
    data class Together(val parts: List<Words>) : Words
}
