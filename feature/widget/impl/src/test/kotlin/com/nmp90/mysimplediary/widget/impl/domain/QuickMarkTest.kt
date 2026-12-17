package com.nmp90.mysimplediary.widget.impl.domain

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeAppearance
import com.nmp90.mysimplediary.appearance.api.FakeLetters
import com.nmp90.mysimplediary.applock.api.FakeAppLock
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class QuickMarkTest {
    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val trackers = FakeTrackers(); private val lock = FakeAppLock(); private val mark = QuickMark(notes, trackers, FakeLetters(), FakeAppearance(), lock, clock)
    private suspend fun marks() = notes.all.value.map { it.track?.level }

    @Test fun `a face is an entry and a change of mind is the same one`() = runBlocking<Unit> { mark.mark(2); clock.advance(5.minutes); mark.mark(4); assertThat(marks()).containsExactly(4); clock.advance(30.minutes); mark.mark(5); assertThat(marks()).containsExactly(4, 5) }
    @Test fun `an entry with words is never changed from outside`() = runBlocking<Unit> { notes.save(NoteDraft(text = "думи", track = Track("feeling", 1))); mark.mark(5); assertThat(marks()).containsExactly(1, 5) }
    @Test fun `it asks about the feeling, else about the first thing, else nothing`() = runBlocking<Unit> { assertThat(mark.asked.first().tracker?.id).isEqualTo("feeling"); trackers.stop("feeling"); mark.mark(3); assertThat(notes.all.value.single().track?.tracker).isEqualTo("sleep"); trackers.stop("sleep"); trackers.stop("food"); assertThat(mark.asked.first().tracker).isNull(); mark.mark(3); assertThat(notes.all.value).hasSize(1) }
    @Test fun `a locked diary does not tell what was chosen`() = runBlocking<Unit> { mark.mark(5); assertThat(mark.asked.first().level).isEqualTo(5); lock.on.value = true; assertThat(mark.asked.first().level).isNull() }
}
