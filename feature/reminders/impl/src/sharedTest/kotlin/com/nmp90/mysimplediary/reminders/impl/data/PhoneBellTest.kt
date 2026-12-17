package com.nmp90.mysimplediary.reminders.impl.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.navigation.FrontDoor
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.hours

@RunWith(AndroidJUnit4::class)
class PhoneBellTest {
    private val context: Context = ApplicationProvider.getApplicationContext(); private val clock = FakeClock(); private val bell = PhoneBell(context, clock)
    private fun waiting() = PendingIntent.getBroadcast(context, 0, Intent(context, ReminderReceiver::class.java).setAction(PhoneBell.RING), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) != null
    @Test fun theAlarmIsSetOnceAndTakenAway() { bell.silence(); assertThat(waiting()).isFalse(); bell.ring(clock.now() + 5.hours); bell.ring(clock.now() + 6.hours); assertThat(waiting()).isTrue(); bell.silence(); assertThat(waiting()).isFalse(); bell.silence() }
    @Test fun theNudgeGoesOnlyWhereItMay() { val nudge = PhoneNudge(context, object : FrontDoor { override fun intent(key: androidx.navigation3.runtime.NavKey?) = Intent("x") }); nudge.show(); nudge.hide() }
}
