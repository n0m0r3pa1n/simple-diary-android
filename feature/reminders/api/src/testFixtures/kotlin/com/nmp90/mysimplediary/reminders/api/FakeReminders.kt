package com.nmp90.mysimplediary.reminders.api

import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

public class FakeReminders(reminder: Reminder = Reminder()) : Reminders {
    override val all: MutableStateFlow<List<Reminder>> = MutableStateFlow(listOf(reminder)); override val daily: Flow<Reminder> = all.map { it.first() }
    override suspend fun set(reminder: Reminder) { all.update { l -> if (l.any { it.id == reminder.id }) l.map { if (it.id == reminder.id) reminder else it } else l + reminder } }
    override suspend fun remove(id: Int) { all.update { l -> l.filterNot { it.id == id && id != Reminder.FIRST } } }
}
