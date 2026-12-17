package com.nmp90.mysimplediary.insights.impl.domain

import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** Days of one kind: how many they are and how they felt on average. */
data class Side(val days: Int, val average: Double)

/**
 * Two things that go together in this diary. Never a cause: only the person knows why.
 * [id] is what a person hides for good, so it never changes. [days] are the days that it was counted from and that are worth opening.
 */
sealed interface Finding {
    val id: String; val days: Set<LocalDate>
    data class Sleep(val good: Side, val bad: Side, override val days: Set<LocalDate>) : Finding { override val id get() = "sleep" }
    /** [tag] with its "#" or a person with the "@". */
    data class Tag(val tag: String, val with: Side, val without: Side, override val days: Set<LocalDate>) : Finding { override val id get() = "tag:$tag" }
    /** [week] has only weekdays with enough days. */
    data class Weekday(val hardest: DayOfWeek, val week: Map<DayOfWeek, Side>, override val days: Set<LocalDate>) : Finding { override val id get() = "weekday" }
    data class Person(val tag: String, val now: Int, val before: Int, val month: LocalDate, override val days: Set<LocalDate>) : Finding { override val id get() = "person:$tag" }
    data class Theme(val tag: String, val top: List<Pair<String, Int>>, override val days: Set<LocalDate>) : Finding { override val id get() = "theme" }
    data class Month(val now: Side, val before: Side, val month: LocalDate, override val days: Set<LocalDate>) : Finding { override val id get() = "month" }
}

/** Looks for them with bounds that keep chance out. The bounds are from docs/REDESIGN.md, part 11, and wait for real diaries to prove them. */
object Findings {
    /** Days on each side of a comparison. */
    const val SIDE: Int = 5
    /** Days of one weekday. */
    const val WEEKDAY: Int = 4
    /** Half a face. Less than this nobody feels. */
    const val DIFFERENCE: Double = .5
    /** Entries about somebody in a month, and how many more than in the month before. */
    const val PERSON: Int = 5; const val MORE: Int = 3
    const val THEME: Int = 5
    /** With fewer marked days there is nothing to compare at all. */
    const val ENOUGH: Int = 2 * SIDE

    // Averages of halves and thirds are not exact numbers; a whole half must count as one.
    private fun far(a: Double, b: Double) = kotlin.math.abs(a - b) >= DIFFERENCE - 1e-9
    private fun side(days: Collection<Double>) = Side(days.size, days.average())

    /** The strongest first within each kind. [hidden] are ids that the person does not want to see again. */
    fun look(d: Diary, hidden: Set<String> = emptySet()): List<Finding> {
        val feeling = d.of(Trackers.FEELING)
        return (listOfNotNull(sleep(d, feeling)) + tags(d, feeling) + listOfNotNull(weekday(feeling), month(d, feeling)) + people(d) + listOfNotNull(theme(d))).filter { it.id !in hidden }
    }

    private fun sleep(d: Diary, feeling: Map<LocalDate, Double>): Finding? {
        // A night is marked on the morning after it, so it belongs to the same day as the feeling.
        val nights = d.of("sleep").filterKeys { it in feeling }; val good = nights.filterValues { it >= 3.5 }.keys; val bad = nights.filterValues { it <= 2.5 }.keys
        if (good.size < SIDE || bad.size < SIDE) return null; val g = side(good.map(feeling::getValue)); val b = side(bad.map(feeling::getValue))
        return if (far(g.average, b.average)) Finding.Sleep(g, b, bad) else null
    }

    private fun tags(d: Diary, feeling: Map<LocalDate, Double>): List<Finding> = d.tags.mapNotNull { (tag, on) ->
        val (with, without) = feeling.entries.partition { it.key in on }; if (with.size < SIDE || without.size < SIDE) return@mapNotNull null
        val w = side(with.map { it.value }); val o = side(without.map { it.value }); if (far(w.average, o.average)) Finding.Tag(tag, w, o, with.mapTo(HashSet()) { it.key }) else null
    }.sortedWith(compareByDescending<Finding.Tag> { kotlin.math.abs(it.with.average - it.without.average) }.thenBy { it.tag })

    private fun weekday(feeling: Map<LocalDate, Double>): Finding? {
        val week = feeling.entries.groupBy { it.key.dayOfWeek }.filterValues { it.size >= WEEKDAY }; if (week.size < 2) return null
        val hardest = week.minBy { (_, l) -> l.map { it.value }.average() }; val others = week.filterKeys { it != hardest.key }.values.flatten().map { it.value }
        return if (hardest.value.map { it.value }.average() < others.average() && far(hardest.value.map { it.value }.average(), others.average())) Finding.Weekday(hardest.key, week.mapValues { (_, l) -> side(l.map { it.value }) }, hardest.value.mapTo(HashSet()) { it.key }) else null
    }

    private fun LocalDate.begins() = LocalDate(year, month, 1)
    private fun month(d: Diary, feeling: Map<LocalDate, Double>): Finding? {
        val now = d.today.begins(); val before = now.minus(1, DateTimeUnit.MONTH); val a = feeling.filterKeys { it >= now }; val b = feeling.filterKeys { it >= before && it < now }
        if (a.size < SIDE || b.size < SIDE) return null; val x = side(a.values); val y = side(b.values); return if (far(x.average, y.average)) Finding.Month(x, y, now, a.keys) else null
    }

    private fun people(d: Diary): List<Finding> {
        val now = d.today.begins(); val before = now.minus(1, DateTimeUnit.MONTH)
        return d.tags.keys.filter { it.startsWith("@") }.mapNotNull { who ->
            val mine = d.notes.filter { who in it.tags }; val a = mine.filter { it.day >= now }; val b = mine.count { it.day >= before && it.day < now }
            if (a.size >= PERSON && a.size - b >= MORE) Finding.Person(who, a.size, b, now, a.mapTo(HashSet()) { it.day }) else null
        }.sortedWith(compareByDescending<Finding.Person> { it.now - it.before }.thenBy { it.tag })
    }

    private fun theme(d: Diary): Finding? {
        val all = d.notes.flatMap { it.tags }.filter { it.startsWith("#") }.groupingBy { it }.eachCount().toList().sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first }); val top = all.firstOrNull() ?: return null
        // Two that share the first place are not a favourite.
        return if (top.second < THEME || all.getOrNull(1)?.second == top.second) null else Finding.Theme(top.first, all.take(3), d.tags.getValue(top.first))
    }
}
