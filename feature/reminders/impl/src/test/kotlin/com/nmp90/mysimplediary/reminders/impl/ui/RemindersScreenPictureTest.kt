package com.nmp90.mysimplediary.reminders.impl.ui

import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.reminders.api.FakeReminders
import com.nmp90.mysimplediary.reminders.impl.domain.Nudge
import kotlinx.datetime.DayOfWeek
import org.junit.Rule
import org.junit.Test

class RemindersScreenPictureTest : PictureTest() {
    @Test fun reminders() = picture("reminders") { RemindersScreen(RemindersState(Reminder(true, days = DayOfWeek.entries.toSet() - DayOfWeek.SATURDAY), true), {}, {}) {} }
    @Test fun `not allowed`() = picture("reminders-not-allowed", Views.take(1)) { RemindersScreen(RemindersState(Reminder(true), false), {}, {}) {} }
}

class RemindersViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    @Test fun `without a day left it is off and the days come back`() { val r = FakeReminders(Reminder(true, days = setOf(DayOfWeek.MONDAY))); val m = RemindersViewModel(r, object : Nudge { override val allowed = false; override fun show() = Unit; override fun hide() = Unit }); m.change { it.copy(days = emptySet()) }; assertThat(r.daily.value).isEqualTo(Reminder(false)); m.change { it.copy(on = true) }; assertThat(r.daily.value.on).isTrue(); m.look() }
}
