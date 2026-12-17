package com.nmp90.mysimplediary.insights.impl.domain

import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** The whole diary as numbers need it. [levels] is the average of a day for each thing that was marked; a day without a mark is not there, because it is not a zero. */
class Diary(notes: List<Note>, val today: LocalDate) {
    val notes: List<Note> = notes.filter { it.day <= today }
    val byDay: Map<LocalDate, List<Note>> = this.notes.groupBy { it.day }
    val levels: Map<String, Map<LocalDate, Double>> = this.notes.filter { it.track != null }.groupBy { it.track!!.tracker }.mapValues { (_, l) -> l.groupBy({ it.day }, { it.track!!.level }).mapValues { it.value.average() } }
    val tags: Map<String, Set<LocalDate>> = HashMap<String, MutableSet<LocalDate>>().also { all -> for (n in this.notes) for (t in n.tags) all.getOrPut(t) { HashSet() } += n.day }
    fun of(tracker: String): Map<LocalDate, Double> = levels[tracker].orEmpty()
}

data class Numbers(val streak: Int, val entriesThisMonth: Int, val words: Int)

object Count {
    private val WORD = Regex("[\\p{L}\\p{N}]+(?:['’-][\\p{L}\\p{N}]+)*")
    fun words(text: String): Int = WORD.findAll(Markdown.plain(text)).count()

    fun numbers(d: Diary): Numbers {
        // Today is not over: a day that is still empty does not break the row.
        var day = if (d.today in d.byDay) d.today else d.today.minus(1, DateTimeUnit.DAY); var streak = 0
        while (day in d.byDay) { streak++; day = day.minus(1, DateTimeUnit.DAY) }
        return Numbers(streak, d.notes.count { it.day.year == d.today.year && it.day.month == d.today.month }, d.notes.sumOf { words(it.text) })
    }

    /** How many times each face was picked this month, from 1 to 5. */
    fun faces(d: Diary, tracker: String): List<Int> { val all = d.notes.filter { it.day.year == d.today.year && it.day.month == d.today.month }.mapNotNull { n -> n.track?.takeIf { it.tracker == tracker }?.level }; return (1..5).map { l -> all.count { it == l } } }

    const val SPAN: Int = 30
    /** The last [SPAN] days, today included. Null is a day that was not marked, and is drawn as a gap. */
    fun chart(d: Diary, tracker: String): List<Pair<LocalDate, Double?>> { val by = d.of(tracker); return (SPAN - 1 downTo 0).map { d.today.minus(it, DateTimeUnit.DAY) }.map { it to by[it] } }
    /** The face for the whole span, when there are enough days for it to mean something. */
    fun mostly(chart: List<Pair<LocalDate, Double?>>): Int? = chart.mapNotNull { it.second }.takeIf { it.size >= 5 }?.average()?.let(Trackers::level)
}
