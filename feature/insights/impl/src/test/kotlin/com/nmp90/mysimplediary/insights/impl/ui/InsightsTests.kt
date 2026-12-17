package com.nmp90.mysimplediary.insights.impl.ui

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Span
import com.nmp90.mysimplediary.insights.api.ui.FindingDaysKey
import com.nmp90.mysimplediary.insights.impl.data.CountedReviews
import com.nmp90.mysimplediary.insights.impl.data.StoredHidden
import com.nmp90.mysimplediary.insights.impl.domain.Finding
import com.nmp90.mysimplediary.insights.impl.domain.Findings
import com.nmp90.mysimplediary.insights.impl.Monday
import com.nmp90.mysimplediary.insights.impl.sixtyDays
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeWholeDiary
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

private val now = DiaryDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined)
internal class World(notes: List<Note> = sixtyDays(), plus: Boolean = true) {
    val notes = FakeNotes(notes); val diary = FakeWholeDiary(this.notes); val plus = FakePlus(plus); val hidden = StoredHidden(InMemoryPreferences()); val trackers = FakeTrackers(); private val clock = FakeClock(); private val reviews = CountedReviews(diary, clock, now)
    fun insights() = InsightsViewModel(diary, trackers, hidden, reviews, plus, clock, now); fun findings() = FindingsViewModel(diary, hidden, clock, now); fun days(id: String) = FindingDaysViewModel(FindingDaysKey(id), diary, trackers, FakePhotos(), clock, now)
    fun <T> of(flow: StateFlow<T?>): T = runBlocking { flow.first { it != null }!! }
}

class InsightsScreenPictureTest : PictureTest() {
    private fun state(plus: Boolean, notes: List<Note> = sixtyDays()) = World(notes, plus).run { of(insights().state) }
    @Test fun free() { val s = state(false); picture("insights-free", listOf(Views[0], Views[2], Views.last())) { InsightsScreen(s, InsightsWays()) } }
    @Test fun plus() { val s = state(true); picture("insights") { InsightsScreen(s, InsightsWays()) } }
    @Test fun `the first days`() { val s = state(false, sixtyDays().filter { it.day > com.nmp90.mysimplediary.insights.impl.Monday.let { m -> kotlinx.datetime.LocalDate(m.year, m.month, 10) } }); picture("insights-first", Views.take(1)) { InsightsScreen(s, InsightsWays()) } }
}
class FindingsScreenPictureTest : PictureTest() {
    @Test fun findings() { val s = World().run { of(findings().state) }; picture("findings") { FindingsScreen(s, {}, {}) {} } }
    @Test fun none() = picture("findings-none", Views.take(1)) { FindingsScreen(FindingsState(12, emptyList()), {}, {}) {} }
}
class FindingDaysScreenPictureTest : PictureTest() { @Test fun days() { val s = World().run { of(days("tag:#sport").state) }; picture("finding-days", listOf(Views[0], Views[2], Views.last())) { FindingDaysScreen(s, {}) {} } } }

class InsightsViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    @Test fun `without Plus only the numbers are counted`() { World(plus = false).run { val m = insights(); of(m.state).run { assertThat(numbers.streak).isEqualTo(60); assertThat(numbers.entriesThisMonth).isEqualTo(26); assertThat(faces.sum()).isEqualTo(12); assertThat(marked).isEqualTo(55); assertThat(missing).isEqualTo(0); assertThat(findings).isEmpty(); assertThat(review).isNull() } } }
    @Test fun `with Plus there is the rest`() { World().run { val m = insights(); of(m.state).run { assertThat(tracker!!.id).isEqualTo("feeling"); assertThat(chart).hasSize(30); assertThat(findings.map { it.id }).containsAtLeast("sleep", "tag:#sport", "weekday"); assertThat(review!!.period).isEqualTo(Period.latest(Span.Week, Monday)) }; m.choose("sleep"); assertThat(of(m.state).tracker!!.id).isEqualTo("sleep"); assertThat(of(m.state).chart.last().second).isNull() } }
    @Test fun `with few days it says how many are missing`() { World(sixtyDays().filter { it.day.day in 11..13 && it.day.month == Monday.month }).run { assertThat(of(insights().state).missing).isEqualTo(Findings.ENOUGH - 3) }; World(emptyList()).run { of(insights().state).run { assertThat(numbers.words).isEqualTo(0); assertThat(missing).isEqualTo(10); assertThat(mostly).isNull() } } }
    @Test fun `a hidden one is gone everywhere and can be taken back at once`() { World().run { val m = findings(); val f = of(m.state).findings.first { it is Finding.Tag }; m.hide(f); assertThat(of(m.state).findings).doesNotContain(f); assertThat(of(insights().state).findings).doesNotContain(f); m.show(f); assertThat(of(m.state).findings).contains(f) } }
    @Test fun `the days behind a tag are its entries`() { World().run { of(days("tag:#sport").state).run { assertThat(entries).hasSize(19); assertThat(entries.all { "#sport" in it.tags }).isTrue(); assertThat(levels.sum()).isEqualTo((finding as Finding.Tag).with.days); assertThat(entries.first().day).isGreaterThan(entries.last().day) }; of(days("weekday").state).run { assertThat(entries.map { it.day.dayOfWeek }.toSet()).hasSize(1) } } }
}
