package com.nmp90.mysimplediary.editor.impl.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** What an empty page offers to begin with: a question, or a template, which is a text with empty places. Those of the person come with Plus, and stay when it ends. */
interface Questions {
    val on: Flow<Boolean>
    suspend fun set(on: Boolean)
    val questions: Flow<List<String>>
    val templates: Flow<List<String>>
    suspend fun setQuestions(all: List<String>)
    suspend fun setTemplates(all: List<String>)
}

/** Which question to ask. Every day begins with the next one, the person's own before those of the diary, and [another] goes further from there through all. */
data class Asked(val day: LocalDate, val another: Int = 0, val own: List<String> = emptyList()) {
    fun of(diary: List<String>): String { val all = own + diary; val first = day.toEpochDays().mod((own.ifEmpty { diary }).size); return all[(first + another) % all.size] }
}
