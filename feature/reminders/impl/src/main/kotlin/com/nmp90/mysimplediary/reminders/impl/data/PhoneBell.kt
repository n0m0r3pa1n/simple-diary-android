package com.nmp90.mysimplediary.reminders.impl.data

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.GraphOwner
import com.nmp90.mysimplediary.dictation.api.ui.DictateKey
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.navigation.FrontDoor
import com.nmp90.mysimplediary.reminders.impl.R
import com.nmp90.mysimplediary.reminders.impl.domain.Bell
import com.nmp90.mysimplediary.reminders.impl.domain.Nudge
import com.nmp90.mysimplediary.reminders.impl.domain.Ringing
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.time.Instant

@Inject @ContributesBinding(AppScope::class)
class PhoneBell(private val context: Context, private val clock: DiaryClock) : Bell {
    private val alarms get() = context.getSystemService(AlarmManager::class.java)
    private fun alarm(flags: Int, at: Instant? = null) = PendingIntent.getBroadcast(context, 0, Intent(context, ReminderReceiver::class.java).setAction(RING).apply { if (at != null) putExtra(AT, at.toEpochMilliseconds()) }, flags or PendingIntent.FLAG_IMMUTABLE)
    // The diary's clock may be ahead of the phone's in the end-to-end tests; the alarm knows only the phone's.
    override fun ring(at: Instant) { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + (at - clock.now()).inWholeMilliseconds, alarm(PendingIntent.FLAG_UPDATE_CURRENT, at)) }
    override fun silence() { alarm(PendingIntent.FLAG_NO_CREATE)?.let { alarms.cancel(it); it.cancel() } }
    internal companion object { const val RING = "diary.ring"; const val AT = "diary.at" }
}

@Inject @ContributesBinding(AppScope::class)
class PhoneNudge(private val context: Context, private val door: FrontDoor) : Nudge {
    private val shown = NotificationManagerCompat.from(context)
    override val allowed: Boolean get() = shown.areNotificationsEnabled()

    @SuppressLint("MissingPermission") // asked for on the screen, and checked by the system's own answer above
    override fun show() {
        if (!allowed) return
        if (Build.VERSION.SDK_INT >= 26) context.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.reminders_title), NotificationManager.IMPORTANCE_DEFAULT))
        fun go(request: Int, intent: Intent) = PendingIntent.getActivity(context, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val write = go(1, door.intent(EditorKey()))
        shown.notify(ID, NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.reminders_small).setColor(context.getColor(R.color.reminders_accent)).setContentTitle(context.getString(R.string.reminders_says)).setContentText(context.getString(R.string.reminders_says_more))
            .setCategory(NotificationCompat.CATEGORY_REMINDER).setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setAutoCancel(true).setContentIntent(write).addAction(0, context.getString(R.string.reminders_write), write).addAction(0, context.getString(R.string.reminders_say), go(2, door.intent(DictateKey()))).build())
    }
    override fun hide() = shown.cancel(ID)
    private companion object { const val CHANNEL = "reminder"; const val ID = 1 }
}

/** What the receiver takes from the app. */
@ContributesTo(AppScope::class) interface RemindersPart { val ringing: Ringing; val scope: CoroutineScope }

/** The alarm itself, and everything after which the alarm must be set again: a restart, an update, another hour, another zone. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val part = (context.applicationContext as GraphOwner).graph as RemindersPart; val later = goAsync()
        part.scope.launch { try { if (intent.action == PhoneBell.RING) part.ringing.rang(Instant.fromEpochMilliseconds(intent.getLongExtra(PhoneBell.AT, 0))) else part.ringing.set() } finally { later.finish() } }
    }
}

