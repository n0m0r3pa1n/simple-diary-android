package com.nmp90.mysimplediary.base

/** The result of something that may fail for a reason the person should hear about. */
sealed interface Outcome<out T> {
    data class Done<T>(val value: T) : Outcome<T>
    data class Failed(val reason: Reason) : Outcome<Nothing>

    /** Each reason has its own words on screen. Anything else is a bug and should crash in tests. */
    enum class Reason { NoSpace, NoConnection, NotAllowed, Damaged }
}

inline fun <T, R> Outcome<T>.map(change: (T) -> R): Outcome<R> = when (this) { is Outcome.Done -> Outcome.Done(change(value)); is Outcome.Failed -> this }
