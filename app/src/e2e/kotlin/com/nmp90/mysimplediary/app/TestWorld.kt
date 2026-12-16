package com.nmp90.mysimplediary.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.base.SystemDiaryClock
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** The world of the end-to-end build. The tests move its clock with a broadcast, and it stays moved after a restart. */
@ContributesTo(AppScope::class) @BindingContainer
object TestWorld { @Provides @SingleIn(AppScope::class) fun clock(context: Context): DiaryClock = MovableClock(context) }

class MovableClock(private val context: Context) : DiaryClock {
    private val real = SystemDiaryClock()
    override fun now() = real.now() + ahead(context)
    override fun zone() = real.zone()
    companion object {
        private fun notes(context: Context) = context.getSharedPreferences("e2e", Context.MODE_PRIVATE)
        fun ahead(context: Context): Duration = notes(context).getLong("minutes", 0).minutes
        fun move(context: Context, minutes: Long) { notes(context).edit().putLong("minutes", notes(context).getLong("minutes", 0) + minutes).commit() }
    }
}

/**
 * `adb shell am broadcast -n com.nmp90.mysimplediary.e2e/com.nmp90.mysimplediary.app.TestRemote --el minutes 1440` moves the clock,
 * `--es tell notes` and `--es tell reminder` say what the app knows, for what has no screen yet.
 */
class TestRemote : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        MovableClock.move(context, intent.getLongExtra("minutes", 0)); val graph = (context.applicationContext as DiaryApplication).graph; val tell = intent.getStringExtra("tell"); val answer = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            graph.opening.state.first { it != DiaryOpening.State.Opening }
            answer.resultData = when (tell) {
                "notes" -> graph.search.search(SearchQuery(to = LocalDate(9999, 1, 1))).first().joinToString("|") { "${it.note.day} ${it.note.time} ${it.note.text}" }
                "marks" -> graph.search.search(SearchQuery(to = LocalDate(9999, 1, 1))).first().mapNotNull { h -> h.note.track?.let { "${it.tracker} ${it.level} ${h.note.text}" } }.joinToString("|")
                "looks" -> graph.search.search(SearchQuery(to = LocalDate(9999, 1, 1))).first().joinToString("|") { "${it.note.background}" }
                "trackers" -> graph.trackers.mine.first().joinToString("|") { it.id }
                "reminder" -> graph.reminders.daily.first().run { "$on $time" }
                else -> graph.clock.today().toString()
            }
            answer.finish()
        }
    }
}
