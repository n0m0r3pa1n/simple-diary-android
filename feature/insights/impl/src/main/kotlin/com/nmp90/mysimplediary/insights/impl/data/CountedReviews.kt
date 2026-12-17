package com.nmp90.mysimplediary.insights.impl.data

import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.insights.api.domain.Reviews
import com.nmp90.mysimplediary.insights.api.domain.Span
import com.nmp90.mysimplediary.insights.impl.R
import com.nmp90.mysimplediary.insights.impl.domain.Count
import com.nmp90.mysimplediary.insights.impl.domain.Diary
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.WholeDiary
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

@Inject @ContributesBinding(AppScope::class)
class CountedReviews(private val diary: WholeDiary, private val clock: DiaryClock, private val dispatchers: DiaryDispatchers) : Reviews {
    override fun of(period: Period, tags: Set<String>): Flow<Review?> = combine(diary.all, clock.days()) { notes, today -> review(period, notes.filter { n -> tags.all { it in n.tags } }, today) }.flowOn(dispatchers.work)

    internal fun review(period: Period, notes: List<Note>, today: LocalDate): Review? {
        val mine = notes.filter { it.day in period.from..period.to && it.day <= today }; if (mine.isEmpty()) return null
        val feeling = Diary(notes, today).of(Trackers.FEELING); val days = generateSequence(period.from) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it <= period.to }.map { it to feeling[it] }.toList()
        val marked = days.mapNotNull { (d, l) -> l?.let { d to it } }; val good = marked.count { Trackers.level(it.second) >= 4 }
        val title = when { marked.isEmpty() -> Words.Many(R.plurals.review_entries, mine.size); period.span == Span.Day -> Words.Res(if (good > 0) R.string.review_good_day else if (Trackers.level(marked[0].second) <= 2) R.string.review_hard_day else R.string.review_okay_day); good * 2 >= marked.size -> Words.Many(R.plurals.review_good, marked.size, listOf(good, marked.size)); else -> Words.Many(R.plurals.review_harder, marked.size, listOf(marked.size - good, marked.size)) }
        return Review(period, mine.size, mine.sumOf { Count.words(it.text) }, days, good, marked.size, title, listOfNotNull(ends(period, marked), about(mine), before(period, feeling, marked)))
    }

    /** The hardest and the best day, when one can be told from the other. */
    private fun ends(period: Period, marked: List<Pair<LocalDate, Double>>): Words? {
        if (period.span == Span.Day || marked.size < 3) return null; val hard = marked.minBy { it.second }; val best = marked.maxBy { it.second }; if (best.second - hard.second < 1) return null
        fun name(d: LocalDate) = if (period.span == Span.Week) Words.Weekday(d) else Words.Day(d)
        return Words.Res(R.string.review_ends, listOf(name(hard.first), name(best.first)))
    }
    private fun about(mine: List<Note>): Words {
        val top = mine.flatMap { it.tags }.groupingBy { it }.eachCount().filterValues { it >= 2 }.toList().sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first }).take(2).map { it.first }
        return when (top.size) { 0 -> Words.Many(R.plurals.review_wrote, mine.size); 1 -> Words.Many(R.plurals.review_wrote_one, mine.size, listOf(mine.size, top[0])); else -> Words.Many(R.plurals.review_wrote_two, mine.size, listOf(mine.size, top[0], top[1])) }
    }
    private fun before(period: Period, feeling: Map<LocalDate, Double>, marked: List<Pair<LocalDate, Double>>): Words? {
        if (period.span == Span.Day || marked.size < 3) return null; val last = period.move(-1); val then = feeling.filterKeys { it in last.from..last.to }.values; if (then.size < 3) return null
        val by = marked.map { it.second }.average() - then.average(); val week = period.span == Span.Week
        return when { by >= .5 -> Words.Res(if (week) R.string.review_better_week else R.string.review_better_month); by <= -.5 -> Words.Res(if (week) R.string.review_harder_week else R.string.review_harder_month); else -> null }
    }
}
