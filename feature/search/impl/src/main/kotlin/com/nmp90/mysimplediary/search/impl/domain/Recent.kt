package com.nmp90.mysimplediary.search.impl.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** The last words that were looked for and found, the newest first. They never leave the phone. */
interface Recent {
    val words: Flow<List<String>>
    suspend fun add(words: String)
    suspend fun forget()
    companion object { const val MOST = 5 }
}

/** How far back to look. */
enum class Since(val days: Int?) { Any(null), Week(7), Month(30), Year(365); fun from(today: LocalDate): LocalDate? = days?.let { today.minus(it - 1, DateTimeUnit.DAY) } }
