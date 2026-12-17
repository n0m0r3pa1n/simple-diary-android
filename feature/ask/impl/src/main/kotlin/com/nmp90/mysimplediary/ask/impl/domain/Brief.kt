package com.nmp90.mysimplediary.ask.impl.domain

import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import kotlinx.datetime.LocalDate

/** What the model is given to read. In English, like the model itself; the words were tried in docs/REDESIGN.md, part 14. */
object Brief {
    const val RULES = "You help a person remember what they wrote in their private diary. You speak warmly and simply, to \"you\".\nRules:\n" +
        "- Use only the entries and numbers you are given. Never add events, people, reasons or feelings that are not in them.\n- If the answer is not in the entries, say it plainly: \"I can't find this in your entries.\"\n" +
        "- The entries were written by the person you answer. \"I\" in an entry is \"you\" in your answer.\n- Give no advice and no diagnosis.\n- No lists, no titles, no emoji. At most 4 sentences."

    fun numbers(r: Review): String = "${r.entries} entries with ${r.words} words" + if (r.marked > 0) ", ${r.good} of the ${r.marked} days with a mood were good or great." else "."

    private val FEELING = listOf("awful", "bad", "okay", "good", "great")
    private const val ROOM = 7_000; private const val LEAST = 160

    /** Oldest first, as a story goes. When there is too much each entry gives the same part of itself, and then only some are taken, evenly. */
    fun facts(entries: List<Note>, numbers: String?, question: String): String {
        val old = entries.sortedWith(compareBy({ it.day }, { it.time }, { it.id })).filter { it.text.isNotBlank() || it.track != null }; val most = ROOM / LEAST; val some = if (old.size <= most) old else List(most) { old[it * old.size / most] }
        val each = ROOM / some.size.coerceAtLeast(1)
        return buildString {
            append("My diary entries:\n\n")
            for (n in some) { val t = Markdown.plain(n.text).replace(Regex("\\s+"), " ").trim(); append('[').append(day(n.day)); n.track?.let { append(", ").append(if (it.tracker == Trackers.FEELING) "mood" else it.tracker.takeIf { w -> w.all { c -> c.isLetter() } } ?: "tracked").append(": ").append(FEELING[it.level - 1]) }; append("]\n").append(if (t.length > each) t.take(each).substringBeforeLast(' ') + "…" else t).append("\n\n") }
            if (numbers != null) append("Counted by the app, and right: ").append(numbers).append("\n\n"); append(question)
        }
    }
    private fun day(d: LocalDate) = "${d.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}, ${d.day} ${d.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${d.year}"
}
