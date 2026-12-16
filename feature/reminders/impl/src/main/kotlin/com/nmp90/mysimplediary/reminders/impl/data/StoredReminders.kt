package com.nmp90.mysimplediary.reminders.impl.data

import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime

@Inject @ContributesBinding(AppScope::class)
class StoredReminders(private val preferences: Preferences) : Reminders {
    override val daily: Flow<Reminder> = combine(preferences.watch(ON), preferences.watch(MINUTE)) { on, minute -> minute.coerceIn(0, 24 * 60 - 1).let { Reminder(on, LocalTime(it / 60, it % 60)) } }
    override suspend fun set(reminder: Reminder) = withContext(NonCancellable) { preferences.set(MINUTE, reminder.time.hour * 60 + reminder.time.minute); preferences.set(ON, reminder.on) }

    private companion object { val ON = Preference.switch("reminder.on", false); val MINUTE = Preference.number("reminder.minute", Reminder().time.run { hour * 60 + minute }) }
}
