package com.nmp90.mysimplediary.dictation.impl.domain

import kotlinx.coroutines.flow.Flow

/** What was said, as text. Recognition gives words; sentences are made here: a pause ends one, and the next begins with a capital letter. */
object Told {
    private const val ENDS = ".!?…"
    /** [said] after everything in [before]. */
    fun add(before: String, said: String): String {
        val words = said.trim(); if (words.isEmpty()) return before; val fresh = before.isBlank() || before.trimEnd().last().let { it in ENDS || it == '\n' } || before.endsWith("\n")
        val sentence = (if (fresh) words.replaceFirstChar { it.uppercaseChar() } else words).let { if (it.last() in ENDS || it.last() in ",;:") it else "$it." }
        return if (before.isEmpty() || before.last().isWhitespace()) before + sentence else "$before $sentence"
    }
    /** The same for words that may still change: they get no full stop yet. */
    fun maybe(before: String, words: String): String = words.trim().let { w -> if (before.isBlank() || before.trimEnd().last() in ENDS) w.replaceFirstChar { it.uppercaseChar() } else w }
    /** Where telling goes on in an entry that has something already: on a line of its own. */
    fun after(text: String): String = text.trimEnd().let { if (it.isEmpty()) "" else "$it\n\n" }
}

/** What the person decided about telling. */
interface DictationChoice { val agreed: Flow<Boolean>; val language: Flow<String?>; suspend fun agree(); suspend fun speak(language: String) }
