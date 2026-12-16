package com.nmp90.mysimplediary.journal.impl.ui

import androidx.lifecycle.ViewModelStore
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.journal.impl.domain.DayPart
import com.nmp90.mysimplediary.notes.api.FakeDayFacts
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import androidx.paging.PagingData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val trackers = FakeTrackers(); private val photos = FakePhotos(mapOf("1" to "/x.jpg"))
    private fun model() = JournalViewModel(notes, FakeDayFacts(notes), trackers, FakeHouse("sea"), photos, clock).also { store.put("m", it) }
    private val store = ViewModelStore()
    /** The days of the screen never end on their own, so the tests close it. */
    private fun screen(body: suspend TestScope.() -> Unit) = runTest(main.dispatcher) { try { body() } finally { store.clear(); runCurrent() } }
    private suspend fun write(text: String, day: Int = 14, track: Track? = null) = notes.save(NoteDraft(day = LocalDate(2026, 12, day), text = text, track = track))!!

    @Test fun `the first day and the day after the first word`() = screen { model().state.test { expectMostRecentItem()!!.run { assertThat(first).isTrue(); assertThat(part).isEqualTo(DayPart.Evening); assertThat(place).isEqualTo("sea"); assertThat(trackers.map { it.id }).containsExactly("feeling", "sleep", "food").inOrder() }; write("дума"); assertThat(expectMostRecentItem()!!.run { first to soFar.map { it.body } }).isEqualTo(false to listOf("дума")); cancelAndIgnoreRemainingEvents() } }
    @Test fun `an entry is shown with its face, title and photo`() = screen {
        write("# Супа\nс Ана\n\n![](photo:1)", track = Track("food", 4)); trackers.stop("food"); write("", track = Track("dragon", 2))
        model().state.test { val (dragon, soup) = expectMostRecentItem()!!.soFar; assertThat(soup.run { listOf(title, shown?.character, shown?.level, photo) }).isEqualTo(listOf("Супа", "bowl", 4, "/x.jpg")); assertThat(dragon.shown).isNull(); cancelAndIgnoreRemainingEvents() }
    }
    @Test fun `earlier days have a line above them and the faces of the day`() = screen {
        write("а", 13, Track("sleep", 2)); write("б", 13, Track("sleep", 5)); write("в", 10); write("днес"); val m = model()
        assertThat(flowOf(m.byDay(PagingData.from(notes.all.value.filter { it.day < LocalDate(2026, 12, 14) }.sortedWith(compareByDescending<com.nmp90.mysimplediary.notes.api.domain.Note> { it.day }.thenByDescending { it.id })), emptyMap())).asSnapshot().map { if (it is JournalItem.Day) "${it.day.day}" else (it as JournalItem.Entry).entry.body }).containsExactly("13", "б", "а", "10", "в").inOrder()
        m.state.first { it != null }!!.faces.run { assertThat(keys).containsExactly(LocalDate(2026, 12, 13)); assertThat(values.single().single().level).isEqualTo(4) }
    }
    @Test fun `today changes at midnight while the screen is open`() = screen {
        write("вечер"); model().state.test { assertThat(expectMostRecentItem()!!.soFar).hasSize(1); clock.set(LocalDateTime(2026, 12, 15, 0, 0)); advanceTimeBy(61_000); expectMostRecentItem()!!.run { assertThat(today).isEqualTo(LocalDate(2026, 12, 15)); assertThat(soFar).isEmpty(); assertThat(part).isEqualTo(DayPart.Night); assertThat(first).isFalse() }; cancelAndIgnoreRemainingEvents() }
    }
    @Test fun `greetings`() = assertThat(listOf(0, 4, 5, 11, 12, 17, 18, 22, 23).map(DayPart::of)).isEqualTo(listOf(DayPart.Night, DayPart.Night, DayPart.Morning, DayPart.Morning, DayPart.Afternoon, DayPart.Afternoon, DayPart.Evening, DayPart.Evening, DayPart.Night))
}
