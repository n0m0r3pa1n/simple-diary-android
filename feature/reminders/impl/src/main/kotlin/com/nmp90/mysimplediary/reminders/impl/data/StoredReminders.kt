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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

@Inject @ContributesBinding(AppScope::class)
class StoredReminders(private val preferences: Preferences) : Reminders {
    override val daily: Flow<Reminder> = combine(preferences.watch(ON), preferences.watch(MINUTE), preferences.watch(DAYS), preferences.watch(SKIP)) { on, minute, days, skip -> minute.coerceIn(0, 24 * 60 - 1).let { Reminder(on, LocalTime(it / 60, it % 60), DayOfWeek.entries.filterTo(LinkedHashSet()) { d -> "${d.isoDayNumber}" in days }, skip) } }.distinctUntilChanged()
    override val all: Flow<List<Reminder>> = combine(daily, preferences.watch(MORE)) { first, more -> listOf(first) + read(more) }.distinctUntilChanged()
    override suspend fun remove(id: Int) = more { l -> l.filterNot { it.id == id } }
    private suspend fun more(change: (List<Reminder>) -> List<Reminder>) = withContext(NonCancellable) { preferences.set(MORE, change(read(preferences.watch(MORE).first())).joinToString("\n") { r -> listOf(r.id, if (r.on) 1 else 0, r.time.hour * 60 + r.time.minute, r.days.map { it.isoDayNumber }.sorted().joinToString(""), if (r.skipWritten) 1 else 0).joinToString(" ") }) }
    private fun read(lines: String): List<Reminder> = lines.lines().mapNotNull { line -> runCatching { line.split(' ').let { (id, on, minute, days, skip) -> Reminder(on == "1", LocalTime(minute.toInt() / 60, minute.toInt() % 60), days.mapTo(LinkedHashSet()) { DayOfWeek(it.digitToInt()) }, skip == "1", id.toInt()) } }.getOrNull() }.filter { it.id != Reminder.FIRST }

    override suspend fun set(reminder: Reminder) = if (reminder.id != Reminder.FIRST) more { l -> if (l.any { it.id == reminder.id }) l.map { if (it.id == reminder.id) reminder else it } else l + reminder } else withContext(NonCancellable) { preferences.set(MINUTE, reminder.time.hour * 60 + reminder.time.minute); preferences.set(DAYS, reminder.days.mapTo(LinkedHashSet()) { "${it.isoDayNumber}" }); preferences.set(SKIP, reminder.skipWritten); preferences.set(ON, reminder.on) }

    private companion object { val MORE = Preference.text("reminder.more", ""); val DAYS = Preference.texts("reminder.days", (1..7).mapTo(LinkedHashSet()) { "$it" }); val SKIP = Preference.switch("reminder.skip", true); val ON = Preference.switch("reminder.on", false); val MINUTE = Preference.number("reminder.minute", Reminder().time.run { hour * 60 + minute }) }
}
