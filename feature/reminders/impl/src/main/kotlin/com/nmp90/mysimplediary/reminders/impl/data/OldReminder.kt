package com.nmp90.mysimplediary.reminders.impl.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Brings over the daily reminder of the old app, once, and stops the alarm it left. */
@Inject @ContributesIntoSet(AppScope::class)
class OldReminder(private val context: Context, private val reminders: Reminders, private val clock: DiaryClock, private val dispatchers: DiaryDispatchers) : StartTask {
    override suspend fun run() = withContext(dispatchers.io) {
        val old = context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
        if (ON !in old && TIME !in old) return@withContext
        // The old app kept a whole moment, of which only the hour and the minute meant anything.
        val time = if (TIME in old) Instant.fromEpochMilliseconds(old.getLong(TIME, 0)).toLocalDateTime(clock.zone()).time.let { LocalTime(it.hour, it.minute) } else Reminder().time
        reminders.set(Reminder(old.getBoolean(ON, false), time))
        stopAlarm()
        // Last, so that being closed halfway only means doing it again.
        old.edit(commit = true) { remove(ON); remove(TIME) }
    }

    private fun stopAlarm() {
        val alarms = context.getSystemService(AlarmManager::class.java); val intent = Intent().setClassName(context.packageName, "com.nmp90.mysimplediary.settings.DailyNotificationReceiver")
        // Android tells the two kinds apart, and the old app has used both over the years.
        for (kind in listOf(PendingIntent.FLAG_IMMUTABLE, if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)) PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_NO_CREATE or kind)?.let { alarms.cancel(it); it.cancel() }
    }

    private companion object { const val ON = "pref_daily_notification"; const val TIME = "pref_time_daily_notification" }
}
