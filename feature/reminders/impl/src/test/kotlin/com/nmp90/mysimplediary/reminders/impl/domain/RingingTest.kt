package com.nmp90.mysimplediary.reminders.impl.domain

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.reminders.impl.data.StoredReminders
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class RingingTest {
    private val sofia = TimeZone.of("Europe/Sofia"); private val daily = Reminder(true, LocalTime(21, 30))
    private fun next(r: Reminder, now: String, zone: TimeZone = sofia) = Schedule.next(r, LocalDateTime.parse(now).toInstant(zone), zone)?.toLocalDateTime(zone)?.toString()

    @Test fun `it never comes at once`() { assertThat(next(daily, "2026-12-14T18:45")).isEqualTo("2026-12-14T21:30"); assertThat(next(daily, "2026-12-14T21:30")).isEqualTo("2026-12-15T21:30"); assertThat(next(daily, "2026-12-14T21:31")).isEqualTo("2026-12-15T21:30"); assertThat(next(daily.copy(on = false), "2026-12-14T18:45")).isNull() }
    @Test fun `only on the chosen days`() { val r = daily.copy(days = setOf(DayOfWeek.MONDAY)); assertThat(next(r, "2026-12-14T18:45")).isEqualTo("2026-12-14T21:30"); assertThat(next(r, "2026-12-14T22:00")).isEqualTo("2026-12-21T21:30"); assertThat(next(daily.copy(days = emptySet()), "2026-12-14T18:45")).isNull() }
    @Test fun `when the clocks change it stays at its hour`() { val r = daily.copy(time = LocalTime(9, 0)); assertThat(next(r, "2027-03-27T10:00")).isEqualTo("2027-03-28T09:00"); assertThat(next(r, "2026-10-24T10:00")).isEqualTo("2026-10-25T09:00"); assertThat(next(daily.copy(time = LocalTime(3, 30)), "2027-03-27T10:00")).isEqualTo("2027-03-28T04:30") }

    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val reminders = StoredReminders(InMemoryPreferences()); private var bell: Instant? = null; private var shown = 0
    private val ringing = Ringing(reminders, notes, clock, object : Bell { override fun ring(at: Instant) { bell = at }; override fun silence() { bell = null } }, object : Nudge { override val allowed = true; override fun show() { shown++ }; override fun hide() = Unit })
    private fun at() = bell?.toLocalDateTime(clock.zone())?.toString()

    @Test fun `the bell follows every change`() = runTest(UnconfinedTestDispatcher()) { val job = launch { ringing.run() }; assertThat(bell).isNull(); reminders.set(daily); assertThat(at()).isEqualTo("2026-12-14T21:30"); reminders.set(daily.copy(time = LocalTime(7, 0))); assertThat(at()).isEqualTo("2026-12-15T07:00"); reminders.set(daily.copy(on = false)); assertThat(bell).isNull(); job.cancel() }
    @Test fun `it speaks and sets itself for the next day`() = runTest { reminders.set(daily); ringing.set(); val planned = bell!!; clock.set(LocalDateTime(2026, 12, 14, 21, 34)); ringing.rang(planned); assertThat(shown).isEqualTo(1); assertThat(at()).isEqualTo("2026-12-15T21:30") }
    @Test fun `a day with an entry is left in peace, unless the person wants otherwise`() = runTest { reminders.set(daily); notes.save(NoteDraft(text = "писах")); evening(); ringing.rang(clock.now()); assertThat(shown).isEqualTo(0); assertThat(bell).isNotNull(); reminders.set(daily.copy(skipWritten = false)); ringing.rang(clock.now()); assertThat(shown).isEqualTo(1) }
    @Test fun `a phone that slept does not ask at night`() = runTest { reminders.set(daily); evening(2.hours); ringing.rang(clock.now() - 2.hours); assertThat(shown).isEqualTo(1); evening(3.hours + 1.minutes); ringing.rang(clock.now() - 3.hours - 1.minutes); assertThat(shown).isEqualTo(1) }
    @Test fun `switched off meanwhile it says nothing`() = runTest { evening(); ringing.rang(clock.now()); assertThat(shown).isEqualTo(0); assertThat(bell).isNull() }
    @Test fun `in another zone it comes at the same hour there`() = runTest { reminders.set(daily); clock.travelTo(TimeZone.of("America/New_York")); ringing.set(); assertThat(at()).isEqualTo("2026-12-14T21:30") }
    private fun evening(late: kotlin.time.Duration = 0.hours) = clock.set((LocalDateTime(2026, 12, 14, 21, 30).toInstant(clock.zone()) + late).toLocalDateTime(clock.zone()))
    private val morning = Reminder(true, LocalTime(8, 0), skipWritten = false, id = 2)
    @Test fun `of several the nearest comes, and each has its own rules`() = runTest {
        reminders.set(daily); reminders.set(morning); ringing.set(); assertThat(at()).isEqualTo("2026-12-14T21:30"); notes.save(NoteDraft(text = "писах")); evening(); ringing.rang(bell!!); assertThat(shown).isEqualTo(0); assertThat(at()).isEqualTo("2026-12-15T08:00")
        clock.set(LocalDateTime(2026, 12, 15, 8, 1)); notes.save(NoteDraft(text = "рано")); ringing.rang(bell!!); assertThat(shown).isEqualTo(1); assertThat(at()).isEqualTo("2026-12-15T21:30")
    }
    @Test fun `the others are kept beside the first, changed and removed`() = runTest {
        val third = Reminder(false, LocalTime(23, 59), setOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY), true, 3); reminders.set(morning); reminders.set(third); assertThat(reminders.all.first()).containsExactly(Reminder(), morning, third).inOrder(); reminders.set(morning.copy(on = false)); assertThat(reminders.all.first()[1].on).isFalse()
        reminders.remove(2); reminders.remove(1); assertThat(reminders.all.first()).containsExactly(Reminder(), third).inOrder(); val p = InMemoryPreferences(); p.set(com.nmp90.mysimplediary.preferences.Preference.text("reminder.more", ""), "junk\n2 1 480 17 0\n3 1 9999 1 1"); assertThat(StoredReminders(p).all.first().map { it.id }).containsExactly(1, 2).inOrder()
    }
    @Test fun `everything chosen is kept`() = runTest { val r = Reminder(true, LocalTime(6, 5), setOf(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY), false); reminders.set(r); assertThat(reminders.daily.first()).isEqualTo(r) }
}
