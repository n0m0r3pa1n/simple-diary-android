package com.nmp90.mysimplediary.tracking.impl.ui

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeLetters
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.tracking.api.ui.OwnTrackerKey
import com.nmp90.mysimplediary.tracking.api.ui.TrackKey
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test

class TrackViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    private val notes = FakeNotes(); private val trackers = FakeTrackers(); private val letters = FakeLetters()
    private fun mark(key: TrackKey = TrackKey("sleep")) = MarkViewModel(key, "n1", trackers, notes, letters, FakeClock())

    @Test fun `a face, words, or both`() { mark().save(2, " Станах в три ") {}; assertThat(notes.all.value.single().run { listOf(text, track, day) }).isEqualTo(listOf("Станах в три", Track("sleep", 2), LocalDate(2026, 12, 14))); notes.all.value = emptyList(); mark().save(4, "") {}; assertThat(notes.all.value.single().run { text to track }).isEqualTo("" to Track("sleep", 4)); notes.all.value = emptyList(); mark().save(null, "само думи") {}; assertThat(notes.all.value.single().track).isNull() }
    @Test fun `pressing save twice makes one entry`() { val m = mark(); var done = 0; m.save(3, "x") { done++ }; m.save(3, "x") { done++ }; assertThat(notes.all.value).hasSize(1) }
    @Test fun `a past day is asked about and the future is today`() { mark(TrackKey("food", LocalDate(2026, 12, 10))).save(1, "") {}; assertThat(notes.all.value.single().day).isEqualTo(LocalDate(2026, 12, 10)); assertThat(mark(TrackKey("food", LocalDate(2027, 1, 1))).day).isNull() }
    @Test fun `something that is not followed any more can still be opened, and nothing unknown`() { assertThat(mark(TrackKey("calm")).tracker.value?.id).isEqualTo("calm"); assertThat(mark(TrackKey("dragon")).tracker.value).isNull() }
    @Test fun `the two lists never overlap`() = runTest { TrackersViewModel(trackers).run { state.test { assertThat(expectMostRecentItem()!!.run { mine.size to more.size }).isEqualTo(3 to 3); start("calm"); assertThat(expectMostRecentItem()!!.run { mine.last().id to full }).isEqualTo("calm" to false); start("energy"); assertThat(expectMostRecentItem()!!.full).isTrue(); stop("sleep"); move("energy", 0); assertThat(expectMostRecentItem()!!.mine.map { it.id }).containsExactly("energy", "feeling", "food", "calm").inOrder() } } }
    @Test fun `an own one is made, and knows the names that are taken`() = runTest {
        OwnTrackerViewModel(OwnTrackerKey(), trackers).run { state.test { val s = expectMostRecentItem()!!; assertThat(s.old).isNull(); assertThat(s.taken).contains(Words.Plain("Sleep")); var made = 0; make("Guitar", "sun", 1) { made++ }; assertThat(made).isEqualTo(1); cancelAndIgnoreRemainingEvents() } }
        OwnTrackerViewModel(OwnTrackerKey("own-Guitar"), trackers).state.test { val s = expectMostRecentItem()!!; assertThat(s.old?.tint).isEqualTo(1); assertThat(s.taken).doesNotContain(Words.Plain("Guitar")) }
    }
    @Test fun `the sixth is not made`() { val full = FakeTrackers(5); var made = 0; OwnTrackerViewModel(OwnTrackerKey(), full).make("x", "sun", 0) { made++ }; assertThat(made).isEqualTo(0) }
}
