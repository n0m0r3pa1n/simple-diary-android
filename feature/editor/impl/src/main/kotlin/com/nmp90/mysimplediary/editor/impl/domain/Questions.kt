package com.nmp90.mysimplediary.editor.impl.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** A question for an empty page. */
interface Questions {
    val on: Flow<Boolean>
    suspend fun set(on: Boolean)

    companion object {
        /** Every day begins with the next question, and "another" goes further from there. */
        fun of(day: LocalDate, another: Int): Int = ((day.toEpochDays() + another) and 0x7FFFFFFF).toInt()
    }
}
