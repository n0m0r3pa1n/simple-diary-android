package com.nmp90.mysimplediary.ai.impl.domain

import com.nmp90.mysimplediary.ai.api.domain.Near
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.Note

/** An entry as the model has read it: one vector for all of it and one for each part, 127 being the largest number in each. [stamp] changes with the words. */
class Read(val stamp: Long, val vectors: List<ByteArray>)

/** What was read of each entry. It is made from the diary and can be made again, so nothing is lost with it. */
interface ReadEntries {
    suspend fun all(): Map<Long, Read>
    suspend fun stamps(): Map<Long, Long>
    suspend fun put(note: Long, read: Read)
    suspend fun remove(notes: Collection<Long>)
    suspend fun clear()
}

/** How closeness is counted. The words around the texts are those the model was taught with, and the numbers were found by trying; see REDESIGN.md, part 14. */
object Closeness {
    /** Under this an entry is about something else. */
    const val ENOUGH = .72
    /** Nor is one much further away than the closest. */
    private const val BEHIND = .08
    private const val SHORT = 40; private const val MOST = 40

    fun stamp(text: String): Long = text.hashCode().toLong() shl 32 xor text.length.toLong()
    fun question(text: String) = "task: search result | query: $text"

    /** What is read of an entry: all of it, and then part by part, because one sentence about work drowns in a day about soup. */
    fun texts(note: Note): List<String> {
        val title = Markdown.title(note.text)?.let { "$it. " }.orEmpty(); val body = Markdown.plain(Markdown.body(note.text)).trim(); val parts = parts(body); if (title.isEmpty() && body.isEmpty()) return emptyList()
        return (listOf(title + body.take(2_000)) + if (parts.size > 1) parts.take(MOST).map { title + it } else emptyList()).map { "title: none | text: ${it.trim()}" }
    }
    /** Sentences, the short ones together with the one before. */
    fun parts(text: String): List<String> { val out = ArrayList<String>(); for (s in text.split(Regex("(?<=[.!?…])\\s+|\\n+")).map { it.trim() }.filter { it.isNotEmpty() }) if (out.isNotEmpty() && (out.last().length < SHORT || s.length < SHORT / 2)) out[out.lastIndex] = "${out.last()} $s" else out += s; return out }

    /** A quarter of the room, and no difference that could be measured. */
    fun small(v: FloatArray): ByteArray { val most = v.maxOf { kotlin.math.abs(it) }.takeIf { it > 0 } ?: 1f; return ByteArray(v.size) { (v[it] / most * 127).toInt().toByte() } }
    fun between(q: FloatArray, v: ByteArray): Double { var s = 0.0; var n = 0.0; for (i in q.indices) { val x = v[i].toDouble(); s += q[i] * x; n += x * x }; return if (n == 0.0) 0.0 else s / kotlin.math.sqrt(n) }

    fun rank(question: FloatArray, read: Map<Long, Read>, among: Set<Long>?, most: Int): List<Near> {
        val all = read.entries.filter { among == null || it.key in among }.mapNotNull { (id, r) -> r.vectors.maxOfOrNull { between(question, it) }?.let { Near(id, it) } }.filter { it.closeness >= ENOUGH }.sortedByDescending { it.closeness }
        return all.takeWhile { it.closeness >= all.first().closeness - BEHIND }.take(most)
    }
}
