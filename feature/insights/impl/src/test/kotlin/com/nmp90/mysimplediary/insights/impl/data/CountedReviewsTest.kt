package com.nmp90.mysimplediary.insights.impl.data

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Span
import com.nmp90.mysimplediary.insights.impl.Monday
import com.nmp90.mysimplediary.insights.impl.R
import com.nmp90.mysimplediary.insights.impl.sixtyDays
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeWholeDiary
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Test
import kotlin.time.Instant

class CountedReviewsTest {
    private val notes = FakeNotes(sixtyDays()); private val reviews = CountedReviews(FakeWholeDiary(notes), FakeClock(), DiaryDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined)); private val week = Period.around(Span.Week, LocalDate(2026, 12, 10)); private var id = 100L
    private fun note(day: Int, level: Int?, text: String = "а", vararg tags: String) = Note(++id, LocalDate(2026, 12, day), null, text, tags.toList(), level?.let { Track("feeling", it) }, changed = Instant.fromEpochMilliseconds(0))
    private fun of(p: Period, vararg n: Note) = reviews.review(p, n.toList(), Monday)

    @Test fun `periods have their edges`() {
        assertThat(week).isEqualTo(Period(Span.Week, LocalDate(2026, 12, 7))); assertThat(week.to).isEqualTo(LocalDate(2026, 12, 13)); Period.around(Span.Month, LocalDate(2028, 2, 29)).run { assertThat(from.day).isEqualTo(1); assertThat(to.day).isEqualTo(29); assertThat(move(12).to).isEqualTo(LocalDate(2029, 2, 28)); assertThat(move(-1).to).isEqualTo(LocalDate(2028, 1, 31)) }; assertThat(Period(Span.Day, Monday).move(-1).to).isEqualTo(LocalDate(2026, 12, 13))
        // On a Monday the week that has just ended is the one to look back at; on a Friday this one.
        assertThat(Period.latest(Span.Week, Monday)).isEqualTo(week); assertThat(Period.latest(Span.Week, LocalDate(2026, 12, 18)).from).isEqualTo(Monday); assertThat(Period.latest(Span.Month, LocalDate(2026, 12, 3)).from).isEqualTo(LocalDate(2026, 11, 1)); assertThat(Period.latest(Span.Month, Monday).from).isEqualTo(LocalDate(2026, 12, 1)); assertThat(Period.latest(Span.Day, Monday).from).isEqualTo(Monday)
    }
    @Test fun `a week in numbers and sentences`() {
        val r = of(week, note(7, 1), note(8, 4, "две думи", "#walk", "@Ана"), note(9, 5, "а", "#walk"), note(11, 3), note(11, 4), note(13, null, "а", "@Ана"), note(14, 5), note(1, 4), note(2, 4), note(3, 4))!!
        assertThat(r.entries).isEqualTo(6); assertThat(r.words).isEqualTo(7); assertThat(r.days).hasSize(7); assertThat(r.days[4].second).isEqualTo(3.5); assertThat(r.days[2].second).isEqualTo(5.0); assertThat(r.days[3].second).isNull(); assertThat(r.marked to r.good).isEqualTo(4 to 3)
        assertThat(r.title).isEqualTo(Words.Many(R.plurals.review_good, 4, listOf(3, 4))); assertThat(r.sentences).containsExactly(Words.Res(R.string.review_ends, listOf(Words.Weekday(LocalDate(2026, 12, 7)), Words.Weekday(LocalDate(2026, 12, 9)))), Words.Many(R.plurals.review_wrote_two, 6, listOf(6, "#walk", "@Ана")), Words.Res(R.string.review_harder_week)).inOrder()
    }
    @Test fun `nothing is said that cannot be told`() {
        assertThat(of(week, note(1, 5))).isNull(); of(week, note(8, null))!!.run { assertThat(title).isEqualTo(Words.Many(R.plurals.review_entries, 1)); assertThat(sentences).containsExactly(Words.Many(R.plurals.review_wrote, 1)) }
        // Days that are alike have no best and no worst, and two days are too few to compare with the week before.
        assertThat(of(week, note(7, 4), note(8, 4), note(9, 4), note(1, 1), note(2, 1))!!.sentences).hasSize(1); of(week, note(7, 1), note(8, 2), note(9, 4))!!.run { assertThat(title).isEqualTo(Words.Many(R.plurals.review_harder, 3, listOf(2, 3))) }
    }
    @Test fun `one day`() {
        fun title(level: Int) = of(Period(Span.Day, LocalDate(2026, 12, 10)), note(10, level, "а", "#walk"), note(10, null, "б", "#walk"))!!.run { assertThat(sentences).containsExactly(Words.Many(R.plurals.review_wrote_one, 2, listOf(2, "#walk"))); title }
        assertThat(listOf(5, 3, 1).map(::title)).containsExactly(Words.Res(R.string.review_good_day), Words.Res(R.string.review_okay_day), Words.Res(R.string.review_hard_day)).inOrder() }
    @Test fun `a month says which day`() { val r = of(Period(Span.Month, LocalDate(2026, 12, 1)), note(2, 2), note(3, 4), note(4, 5))!!; assertThat(r.sentences.first()).isEqualTo(Words.Res(R.string.review_ends, listOf(Words.Day(LocalDate(2026, 12, 2)), Words.Day(LocalDate(2026, 12, 4))))); assertThat(r.days).hasSize(31) }
    @Test fun `only of what was chosen`() = runTest { val all = reviews.of(week).first()!!; val sport = reviews.of(week, setOf("#sport")).first()!!; assertThat(sport.entries).isLessThan(all.entries); assertThat(reviews.of(week, setOf("#sport", "@Ana")).first()).isNull() }
    @Test fun `what is hidden is remembered`() = runTest { val p = InMemoryPreferences(); StoredHidden(p).run { hide("tag:@Ана"); hide("sleep"); show("sleep") }; assertThat(StoredHidden(p).ids.first()).containsExactly("tag:@Ана") }
}
