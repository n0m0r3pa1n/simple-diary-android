package com.nmp90.mysimplediary.insights.api.domain

import com.nmp90.mysimplediary.base.Words
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

public enum class Span { Day, Week, Month }

/** A day, a week from Monday to Sunday, or a month. */
public data class Period(val span: Span, val from: LocalDate) {
    public val to: LocalDate get() = when (span) { Span.Day -> from; Span.Week -> from.plus(6, DateTimeUnit.DAY); Span.Month -> from.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY) }
    /** [by] periods later, or earlier when it is less than zero. */
    public fun move(by: Int): Period = copy(from = when (span) { Span.Day -> from.plus(by, DateTimeUnit.DAY); Span.Week -> from.plus(7 * by, DateTimeUnit.DAY); Span.Month -> from.plus(by, DateTimeUnit.MONTH) })

    public companion object {
        public fun around(span: Span, day: LocalDate): Period = Period(span, when (span) { Span.Day -> day; Span.Week -> day.minus(day.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY); Span.Month -> LocalDate(day.year, day.month, 1) })
        /** The one that is worth looking back at: the last that is over while the present one has barely begun. */
        public fun latest(span: Span, today: LocalDate): Period = around(span, today).let { val young = when (span) { Span.Day -> false; Span.Week -> today.dayOfWeek.isoDayNumber <= 3; Span.Month -> today.day <= 7 }; if (young) it.move(-1) else it }
    }
}

/**
 * A period in numbers and ready sentences, counted on the phone without any AI. [days] has every day of it, with null where nothing was marked.
 * [good] of the [marked] days were good or great.
 */
public data class Review(val period: Period, val entries: Int, val words: Int, val days: List<Pair<LocalDate, Double?>>, val good: Int, val marked: Int, val title: Words, val sentences: List<Words>)

public interface Reviews {
    /** Only of entries that have all the [tags]. Null when there is none in the period. */
    public fun of(period: Period, tags: Set<String> = emptySet()): Flow<Review?>
}
