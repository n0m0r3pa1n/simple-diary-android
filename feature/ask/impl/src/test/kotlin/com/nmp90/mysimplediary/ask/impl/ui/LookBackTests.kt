package com.nmp90.mysimplediary.ask.impl.ui

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.api.FakeTeller
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.insights.api.FakeReviews
import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.insights.api.domain.Span
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeSearch
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

private val monday = LocalDate(2026, 12, 14); private val week = Period.latest(Span.Week, monday)
internal fun review(p: Period) = Review(p, 16, 812, generateSequence(p.from) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it <= p.to }.mapIndexed { i, d -> d to listOf(2.0, 3.0, 5.0, null, 4.0, 4.5, 5.0)[i % 7] }.toList(), 4, 6, Words.Plain("Good or great on 4 of 6 days."), listOf(Words.Plain("The hardest day was Monday, and the best was Wednesday."), Words.Plain("You wrote 16 entries, most often about #walk and @Ana.")))
private val run = EntryBrief.of(1, LocalDate(2026, 12, 12), LocalTime(9, 5), "# Morning run\nCold hands, clear head.", Shown(Words.Plain("Feeling"), "cat", 0, 5), listOf("#sport"), null, null) { null }

class LookBackScreenPictureTest : PictureTest() {
    private val state = LookBackState(monday, week, known = listOf("#walk", "@Ana"), review = review(week), entries = listOf(run))
    @Test fun week() = picture("look-back") { LookBackScreen(state, LookBackWays()) }
    @Test fun month() = Period.latest(Span.Month, monday).let { p -> picture("look-back-month", Views.take(1)) { LookBackScreen(state.copy(period = p, review = review(p), tags = setOf("#walk", "@Ana")), LookBackWays()) } }
    @Test fun told() = picture("look-back-told", Views.take(1)) { LookBackScreen(state.copy(said = "It started heavy and got lighter. On Monday the release slipped. From Wednesday on you wrote about the gym and a long walk in the park."), LookBackWays()) }
    @Test fun nothing() = picture("look-back-nothing", Views.take(1)) { LookBackScreen(state.copy(review = null, entries = emptyList()), LookBackWays()) }
}
class TagsSheetPictureTest : PictureTest() { @Test fun tags() = picture("look-back-tags", Views.take(1)) { TagsSheet(setOf("#walk"), listOf("#walk", "@Ana", "#sport", "#food"), {}, {}) } }

class LookBackViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val notes = FakeNotes(listOf(13 to "#walk", 12 to "#sport", 1 to "#walk").mapIndexed { i, (d, t) -> Note(i + 1L, LocalDate(2026, 12, d), null, "ден $d", listOf(t), changed = Instant.fromEpochMilliseconds(0)) }); private val reviews = FakeReviews { p, _ -> review(p) }; private val search = FakeSearch(notes)
    private val teller = FakeTeller(on = false); private val m by lazy { LookBackViewModel(reviews, notes, search, FakeTrackers(), FakePhotos(), teller, FakeClock()) }; private fun now() = runBlocking { m.state.first { it != null }!! }
    @Test fun `it opens on the week that has just ended`() { now().run { assertThat(period).isEqualTo(week); assertThat(known).containsExactly("#walk", "#sport"); assertThat(last).isFalse() } }
    @Test fun `it goes back and never into the days to come`() { now(); m.move(-1); assertThat(now().period.from).isEqualTo(LocalDate(2026, 11, 30)); m.move(2); assertThat(now().period.from).isEqualTo(monday); assertThat(now().last).isTrue(); m.move(1); assertThat(now().period.from).isEqualTo(monday); m.span(Span.Month); assertThat(now().period.from).isEqualTo(LocalDate(2026, 12, 1)); m.span(Span.Day); assertThat(now().period.from).isEqualTo(monday) }
    @Test fun `only what was chosen is ever asked for`() { now(); m.toggle("#walk"); assertThat(now().entries.map { it.body }).containsExactly("ден 13"); assertThat(search.asked.last().tags).containsExactly("#walk"); assertThat(search.asked.last().to).isEqualTo(LocalDate(2026, 12, 13)); assertThat(reviews.asked.last().second).containsExactly("#walk"); m.toggle("#sport"); assertThat(now().tags).hasSize(2); m.toggle("#walk"); m.wholeDiary(); assertThat(now().tags).isEmpty() }
    @Test fun `the model writes over the numbers and only of what was chosen`() { teller.ready.value = true; m.toggle("#sport"); runBlocking { m.state.first { it?.said == "It started heavy and got lighter." && !it.writing } }!!.run { assertThat(review).isNotNull() }; teller.given.last().run { assertThat(this).contains("ден 12"); assertThat(this).doesNotContain("ден 13"); assertThat(this).contains("16 entries with 812 words, 4 of the 6 days") } }
    @Test fun `without entries or when it is cut off there are only the numbers`() { teller.ready.value = true; teller.ends = false; m.toggle("#walk"); assertThat(now().said).isNull(); assertThat(now().writing).isFalse(); teller.given.clear(); m.toggle("#none"); assertThat(now().entries).isEmpty(); assertThat(teller.given).isEmpty() }
    @Test fun `it is kept as an entry of today and opened`() { var opened = 0L; m.keep("# Week\nGood.") { opened = it }; val n = notes.all.value.last(); assertThat(opened).isEqualTo(n.id); assertThat(n.day).isEqualTo(monday); assertThat(n.text).isEqualTo("# Week\nGood.") }
}
