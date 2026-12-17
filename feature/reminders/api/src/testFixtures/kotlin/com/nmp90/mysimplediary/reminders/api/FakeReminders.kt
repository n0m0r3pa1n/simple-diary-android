package com.nmp90.mysimplediary.reminders.api

import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import kotlinx.coroutines.flow.MutableStateFlow

public class FakeReminders(reminder: Reminder = Reminder()) : Reminders { override val daily: MutableStateFlow<Reminder> = MutableStateFlow(reminder); override suspend fun set(reminder: Reminder) { daily.value = reminder } }
