package com.nmp90.mysimplediary.notes.impl.domain

import com.nmp90.mysimplediary.markdown.Markdown

/** What was typed in the search, as the index wants it and as the eye finds it. */
internal class Finding(typed: String) {
    private val words = typed.split(Regex("[^\\p{L}\\p{N}]+")).filter(String::isNotEmpty)
    val nothing = words.isEmpty()

    /** Each word by its beginning, all of them somewhere in the entry. Quoted, so that no word is taken for a command. */
    val match: String? = if (nothing) null else words.joinToString(" ") { "\"$it*\"" }

    private val seen = if (nothing) null else Regex("(?<![\\p{L}\\p{N}])(?:${words.sortedByDescending { it.length }.joinToString("|", transform = Regex::escape)})", RegexOption.IGNORE_CASE)
    fun marks(text: String): List<IntRange> = seen?.findAll(text)?.map { it.range }?.toList().orEmpty()

    /** A piece of plain text with the first found word in it. */
    fun snippet(text: String): String {
        val plain = Markdown.plain(Markdown.body(text)).replace('\n', ' '); if (plain.length <= LENGTH) return plain
        val at = marks(plain).firstOrNull()?.first ?: 0
        if (at < LENGTH * 2 / 3) return plain.take(LENGTH).substringBeforeLast(' ') + "…"
        val from = plain.indexOf(' ', at - LENGTH / 3).let { if (it in 0 until at) it + 1 else at }
        return "…" + plain.substring(from).let { if (it.length <= LENGTH) it else it.take(LENGTH).substringBeforeLast(' ') + "…" }
    }

    private companion object { const val LENGTH = 140 }
}
