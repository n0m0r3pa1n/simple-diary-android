package com.nmp90.mysimplediary.reminders.impl.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OldReminderTest {
    private val context: Context = ApplicationProvider.getApplicationContext(); private val clock = FakeClock()
    private val old = context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
    private val reminders = StoredReminders(InMemoryPreferences()); private val task = OldReminder(context, reminders, clock, DiaryDispatchers())
    private val intent = Intent().setClassName(context.packageName, "com.nmp90.mysimplediary.settings.DailyNotificationReceiver")
    @Before fun clean() = old.edit(commit = true) { clear() }

    @Test fun theOldHourIsKept() = runBlocking<Unit> {
        old.edit(commit = true) { putBoolean("pref_daily_notification", true); putLong("pref_time_daily_notification", LocalDateTime(2019, 7, 3, 20, 15, 42).toInstant(clock.zone()).toEpochMilliseconds()); putString("other", "stays") }
        task.run(); assertThat(reminders.daily.first()).isEqualTo(Reminder(true, LocalTime(20, 15))); assertThat(old.all.keys).containsExactly("other")
        reminders.set(Reminder(false, LocalTime(7, 0))); task.run(); assertThat(reminders.daily.first()).isEqualTo(Reminder(false, LocalTime(7, 0)))
    }
    @Test fun switchedOffStaysOff() = runBlocking<Unit> { old.edit(commit = true) { putBoolean("pref_daily_notification", false) }; task.run(); assertThat(reminders.daily.first()).isEqualTo(Reminder(false, LocalTime(21, 30))) }
    @Test fun aNewPhoneHasNoReminder() = runBlocking<Unit> { task.run(); assertThat(reminders.daily.first()).isEqualTo(Reminder()) }
    @Test fun theOldAlarmIsStopped() = runBlocking<Unit> {
        val alarm = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE); context.getSystemService(AlarmManager::class.java).setInexactRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 3_600_000, AlarmManager.INTERVAL_DAY, alarm)
        old.edit(commit = true) { putBoolean("pref_daily_notification", true) }; task.run()
        assertThat(PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)).isNull()
    }
}
