package com.nmp90.mysimplediary.speech

import kotlinx.coroutines.flow.Flow

/** Where speech in a language becomes text: on the phone itself, at the service of the phone over the internet, or nowhere. */
enum class Hearing { OnPhone, Online, Nowhere }

sealed interface Heard {
    /** What it sounds like so far. It may still change. */
    data class Maybe(val text: String) : Heard
    data class Surely(val text: String) : Heard
    /** How loud it is, from 0 to 1, for something that moves on the screen. */
    data class Loud(val level: Float) : Heard
    /** It does not listen any more. [Silence] is usual after a pause in the talking. */
    data class Ended(val why: Why) : Heard
    enum class Why { Silence, NoConnection, NotAllowed, Broken }
}

/** Turns speech into text. The sound itself is never given to anyone here, and nothing of it is written anywhere. */
interface Ear {
    suspend fun hears(language: String): Hearing
    /** Listens from the moment it is collected until [Heard.Ended], or until the collecting stops. [language] is as in "bg-BG". */
    fun listen(language: String): Flow<Heard>
}
