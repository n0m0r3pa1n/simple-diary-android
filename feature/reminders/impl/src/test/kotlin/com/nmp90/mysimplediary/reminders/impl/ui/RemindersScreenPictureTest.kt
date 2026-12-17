package com.nmp90.mysimplediary.reminders.impl.ui

import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.reminders.api.FakeReminders
import com.nmp90.mysimplediary.reminders.impl.domain.Nudge
import com.nmp90.mysimplediary.plus.api.FakePlus
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test

class RemindersScreenPictureTest : PictureTest() {
    @Test fun reminders() = picture("reminders") { RemindersScreen(RemindersState(listOf(Reminder(true, days = DayOfWeek.entries.toSet() - DayOfWeek.SATURDAY)), true), {}, {}) { _, _ -> } }
    @Test fun `two with plus`() = picture("reminders-two", Views.take(1)) { RemindersScreen(RemindersState(listOf(Reminder(true), Reminder(true, LocalTime(8, 0), id = 2)), true, true), {}, {}) { _, _ -> } }
    @Test fun `not allowed`() = picture("reminders-not-allowed", Views.take(1)) { RemindersScreen(RemindersState(listOf(Reminder(true)), false), {}, {}) { _, _ -> } }
}

class RemindersViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    @Test fun `without a day left it is off and the days come back`() { val r = FakeReminders(Reminder(true, days = setOf(DayOfWeek.MONDAY))); val m = RemindersViewModel(r, object : Nudge { override val allowed = false; override fun show() = Unit; override fun hide() = Unit }, FakePlus()); m.change(1) { it.copy(days = emptySet()) }; assertThat(r.all.value.single()).isEqualTo(Reminder(false)); m.change(1) { it.copy(on = true) }; assertThat(r.all.value.single().on).isTrue(); m.change(9) { it.copy(on = false) }; assertThat(r.all.value).hasSize(1); m.look() }
    @Test fun `others are added for another part of the day, up to five, and removed`() { val r = FakeReminders(Reminder(true)); val m = RemindersViewModel(r, object : Nudge { override val allowed = true; override fun show() = Unit; override fun hide() = Unit }, FakePlus(true)); repeat(7) { m.add() }; assertThat(r.all.value.map { it.id }).containsExactly(1, 2, 3, 4, 5).inOrder(); assertThat(r.all.value.map { it.time.hour }).containsExactly(21, 8, 14, 14, 14).inOrder(); m.remove(3); m.add(); assertThat(r.all.value.map { it.id }).containsExactly(1, 2, 4, 5, 6).inOrder() }
}
