package com.nmp90.mysimplediary.base

/** Text that will be shown later, when the language is known. [Res] names a string resource of the module that made it. */
sealed interface Words {
    data class Res(val id: Int, val args: List<Any> = emptyList()) : Words
    data class Plain(val text: String) : Words
    /** Several, one after another with commas. */
    data class Together(val parts: List<Words>) : Words
}
