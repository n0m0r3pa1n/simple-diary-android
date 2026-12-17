package com.nmp90.mysimplediary.ask.impl.domain

import com.nmp90.mysimplediary.ai.api.domain.Meaning
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.insights.api.domain.Reviews
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.NotesSearch
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/** The entries an answer stands on, the numbers for those days when they were counted, and what was understood. No entries means that there is no answer, whoever is asked. */
data class Ground(val question: Question, val entries: List<Note>, val review: Review? = null)

/** Finds what an answer may stand on. By date and by tag it is a plain question to the database, so nothing else is ever read; by meaning it looks only among those. */
@Inject
class Asking(private val notes: NotesRepository, private val search: NotesSearch, private val reviews: Reviews, private val meaning: Meaning) {
    suspend fun ground(text: String, today: LocalDate, only: Set<String>): Ground {
        val q = Understand.question(text, today, notes.tags().first().map { it.tag }); val tags = only + q.tags; val within = SearchQuery(tags = tags, from = q.days?.from, to = q.days?.to?.let { minOf(it, today) })
        val found = when {
            q.felt.isNotEmpty() -> search(within.copy(tracker = Trackers.FEELING, levels = q.felt)).take(LAST)
            q.about.isEmpty() -> if (within.isEmpty) emptyList() else search(within).let { if (q.days == null) it.take(MOST) else it }
            else -> about(text, q, within)
        }
        return Ground(q, found, if (q.about.isEmpty() && q.felt.isEmpty() && found.isNotEmpty()) q.days?.period?.let { reviews.of(it, tags).first() } else null)
    }

    private suspend fun search(q: SearchQuery) = search.search(q).first().map { it.note }

    /** First those that say the words, all of them before some of them, and then those that mean it. */
    private suspend fun about(text: String, q: Question, within: SearchQuery): List<Note> {
        val words = q.about.map { it.lowercase() }.distinct(); val said = LinkedHashMap<Long, Pair<Note, Int>>()
        for (w in words) for (n in search(within.copy(words = beginning(w)))) said[n.id] = n to (said[n.id]?.second ?: 0) + 1
        val among = if (within.isEmpty) null else search(within).map { it.id }.toSet(); val near = meaning.near(text, among, MOST).mapNotNull { m -> said[m.note]?.first ?: notes.note(m.note).first() }
        val all = said.values.filter { it.second == words.size }.map { it.first }; val some = said.values.filter { it.second in 1 until words.size }.sortedByDescending { it.second }.map { it.first }
        return (all.take(MOST / 2) + near + all.drop(MOST / 2) + if (near.isEmpty()) some else emptyList()).distinctBy { it.id }.take(MOST)
    }
    /** Words change their ends: "worried" and "worrying", "работа" and "работата". Search finds a word by its beginning. */
    private fun beginning(w: String) = if (w.length > 5) w.take(maxOf(5, w.length * 2 / 3)) else w

    companion object { const val MOST = 8; private const val LAST = 3 }
}
