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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

@Inject @ContributesBinding(AppScope::class)
class StoredReminders(private val preferences: Preferences) : Reminders {
    override val daily: Flow<Reminder> = combine(preferences.watch(ON), preferences.watch(MINUTE), preferences.watch(DAYS), preferences.watch(SKIP)) { on, minute, days, skip -> minute.coerceIn(0, 24 * 60 - 1).let { Reminder(on, LocalTime(it / 60, it % 60), DayOfWeek.entries.filterTo(LinkedHashSet()) { d -> "${d.isoDayNumber}" in days }, skip) } }.distinctUntilChanged()
    override suspend fun set(reminder: Reminder) = withContext(NonCancellable) { preferences.set(MINUTE, reminder.time.hour * 60 + reminder.time.minute); preferences.set(DAYS, reminder.days.mapTo(LinkedHashSet()) { "${it.isoDayNumber}" }); preferences.set(SKIP, reminder.skipWritten); preferences.set(ON, reminder.on) }

    private companion object { val DAYS = Preference.texts("reminder.days", (1..7).mapTo(LinkedHashSet()) { "$it" }); val SKIP = Preference.switch("reminder.skip", true); val ON = Preference.switch("reminder.on", false); val MINUTE = Preference.number("reminder.minute", Reminder().time.run { hour * 60 + minute }) }
}
