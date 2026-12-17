package com.nmp90.mysimplediary.calendar.impl.ui

import com.nmp90.mysimplediary.notes.api.FakeMemories
import com.nmp90.mysimplediary.plus.api.FakePlus
import kotlinx.coroutines.flow.first
import com.nmp90.mysimplediary.notes.api.domain.Note
import kotlin.time.Instant
import androidx.lifecycle.ViewModelStore
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.calendar.api.ui.DayKey
import com.nmp90.mysimplediary.notes.api.FakeDayFacts
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test

private val today = LocalDate(2026, 12, 14)
private fun day(d: Int, month: Int = 12) = LocalDate(2026, month, d)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val trackers = FakeTrackers(); private val store = ViewModelStore()
    private fun test(body: suspend TestScope.() -> Unit) = runTest(main.dispatcher) { try { body() } finally { store.clear(); runCurrent() } }
    private suspend fun write(text: String, d: LocalDate = today, track: Track? = null) = notes.save(NoteDraft(day = d, text = text, track = track))!!
    private val plus = FakePlus()
    private fun TestScope.calendar() = CalendarViewModel(notes, FakeDayFacts(notes), trackers, FakePhotos(), FakeMemories(notes), plus, clock).also { store.put("c", it); it.state.launchIn(backgroundScope); runCurrent() }
    private fun TestScope.day(d: LocalDate) = DayViewModel(DayKey(d), notes, FakeDayFacts(notes), trackers, FakePhotos(), clock).also { store.put("d", it); it.state.launchIn(backgroundScope); runCurrent() }

    @Test fun `days are colored by what is chosen, with the average, and an unmarked day has no color`() = test {
        write("а", day(13), Track("feeling", 5)); write("б", day(13), Track("feeling", 2)); write("в", day(13), Track("sleep", 1)); write("г", day(10)); val m = calendar()
        m.state.value!!.run { assertThat(tracker).isEqualTo("feeling"); assertThat(days).isEqualTo(mapOf(day(13) to (3 to 4), day(10) to (1 to null))); assertThat(chosen).isEqualTo(today) }
        m.colorBy("sleep"); runCurrent(); assertThat(m.state.value!!.days[day(13)]).isEqualTo(3 to 1)
        trackers.stop("sleep"); runCurrent(); assertThat(m.state.value!!.tracker).isEqualTo("feeling"); trackers.stop("feeling"); trackers.stop("food"); runCurrent(); m.state.value!!.run { assertThat(tracker).isNull(); assertThat(days[day(13)]).isEqualTo(3 to null) }
    }
    @Test fun `months go back as far as one likes and not into the future`() = test { val m = calendar(); m.go(1); runCurrent(); assertThat(m.state.value!!.month).isEqualTo(day(1)); m.go(-13); runCurrent(); assertThat(m.state.value!!.month).isEqualTo(LocalDate(2025, 11, 1)); m.choose(day(20)); m.choose(day(3)); runCurrent(); assertThat(m.state.value!!.run { month to chosen }).isEqualTo(day(1) to day(3)) }
    @Test fun `the chosen day shows its entries`() = test { write("а", day(5)); val m = calendar(); m.choose(day(5)); runCurrent(); assertThat(m.state.value!!.entries.map { it.body }).containsExactly("а") }
    @Test fun `a day has its faces and entries and one walks to the next`() = test {
        write("сън", day(13), Track("sleep", 2)); write("вчера", day(12)); val m = day(day(13)); m.state.value!!.run { assertThat(faces.map { it.character to it.level }).containsExactly("sleepy-dog" to 2); assertThat(entries).hasSize(1) }
        m.go(-1); runCurrent(); assertThat(m.state.value!!.entries.single().body).isEqualTo("вчера"); m.go(2); m.go(1); m.go(1); runCurrent(); assertThat(m.state.value!!.day).isEqualTo(today)
    }
}

private val trackers = listOf("Feeling" to "cat", "Sleep" to "sleepy-dog", "Food" to "bowl").map { (n, c) -> Tracker(n.lowercase(), Words.Plain(n), Words.Plain(n), c) }
private fun face(i: Int, level: Int) = Shown(trackers[i].name, trackers[i].character, 0, level)
private val entries = listOf(EntryBrief.of(1, day(13), LocalTime(21, 10), "# Calm Sunday\nSlept in and went for a long walk in the park. Coffee with Ana.", face(0, 5), listOf("#walk"), null, null) { null }, EntryBrief.of(2, day(13), LocalTime(9, 30), "Nine hours and no alarm.", face(1, 5), emptyList(), null, null) { null })

class CalendarScreenPictureTest : PictureTest() {
    private val levels = listOf(null, 3, 4, 4, 2, 4, 4, 2, 3, 5, 4, 4, 5, 5).mapIndexed { i, l -> day(i + 1) to ((if (l == null) 1 else 2) to l) }.toMap()
    private val state = CalendarState(today, day(1), day(13), trackers, "feeling", levels, entries)
    @Test fun calendar() = picture("calendar") { CalendarScreen(state, CalendarWays()) }
    @Test fun `an empty day and nothing followed`() = picture("calendar-empty", Views.take(1)) { CalendarScreen(state.copy(chosen = today, trackers = emptyList(), tracker = null, days = levels.mapValues { it.value.first to null }, entries = emptyList()), CalendarWays()) }
}
class DayScreenPictureTest : PictureTest() {
    @Test fun day() = picture("day") { DayScreen(DayState(day(13), today, listOf(face(0, 5), face(1, 5), face(2, 4)), entries), {}, {}, {}, {}, {}) }
    @Test fun `an empty day`() = picture("day-empty", Views.take(3)) { DayScreen(DayState(today, today), {}, {}, {}, {}, {}) }
}

class OnThisDayScreenPictureTest : PictureTest() {
    private fun entry(id: Long, year: Int, text: String, background: String? = null) = com.nmp90.mysimplediary.richtext.EntryBrief.of(id, LocalDate(year, 12, 14), null, text, com.nmp90.mysimplediary.richtext.Shown(com.nmp90.mysimplediary.base.Words.Plain("Feeling"), "cat", 0, 5), emptyList(), background, null) { null }
    private val state = OnThisDayState(LocalDate(2026, 12, 14), listOf(entry(1, 2025, "# First snow of the year\nWoke up and everything was white.", "color:sky"), entry(2, 2023, "# Boxes everywhere\nFirst night in the new flat.")), listOf(2024), LocalDate(2023, 3, 4))
    @Test fun memories() = picture("memories") { OnThisDayScreen(state, {}, {}, {}) }
    @Test fun none() = picture("memories-none", com.nmp90.mysimplediary.testing.Views.take(1)) { OnThisDayScreen(OnThisDayState(LocalDate(2026, 12, 14), first = LocalDate(2026, 3, 4)), {}, {}, {}) }
}

class OnThisDayViewModelTest {
    @get:org.junit.Rule val main = com.nmp90.mysimplediary.base.MainDispatcherRule()
    private fun state(vararg days: LocalDate) = kotlinx.coroutines.runBlocking { val n = FakeNotes(days.mapIndexed { i, d -> Note(i + 1L, d, null, "ден $d", changed = Instant.fromEpochMilliseconds(0)) }); OnThisDayViewModel(FakeMemories(n), FakeTrackers(), FakePhotos(), com.nmp90.mysimplediary.base.FakeClock()).state.first { it != null }!! }
    @Test fun `years without an entry are named, but not those before the diary`() {
        state(LocalDate(2025, 12, 14), LocalDate(2022, 3, 1)).run { assertThat(entries).hasSize(1); assertThat(empty).containsExactly(2024, 2023, 2022).inOrder(); assertThat(first).isEqualTo(LocalDate(2022, 3, 1)) }
        // The diary began after this date of its first year, so that year has nothing to miss.
        assertThat(state(LocalDate(2024, 12, 20), LocalDate(2025, 12, 14)).empty).isEmpty(); state().run { assertThat(entries).isEmpty(); assertThat(empty).isEmpty(); assertThat(first).isNull() }
    }
}
