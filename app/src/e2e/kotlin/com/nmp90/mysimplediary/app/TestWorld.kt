package com.nmp90.mysimplediary.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nmp90.mysimplediary.ai.impl.domain.Catalogue
import com.nmp90.mysimplediary.ai.impl.domain.PhoneFacts
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.billing.Shop
import com.nmp90.mysimplediary.drive.Drive
import com.nmp90.mysimplediary.ondeviceai.Engines
import com.nmp90.mysimplediary.speech.Ear
import com.nmp90.mysimplediary.notes.api.domain.ArchivedNote
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.NotesArchive
import com.nmp90.mysimplediary.notes.api.domain.Track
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
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** The world of the end-to-end build. The tests move its clock with a broadcast, and it stays moved after a restart. */
@ContributesTo(AppScope::class) @BindingContainer
object TestWorld {
    @Provides @SingleIn(AppScope::class) fun clock(context: Context): DiaryClock = MovableClock(context)
    @Provides @SingleIn(AppScope::class) fun drive(context: Context): Drive = TestDrive(context)
    @Provides @SingleIn(AppScope::class) fun ear(): Ear = TestEar()
    @Provides fun engines(): Engines = TestEngines()
    @Provides fun phone(context: Context): PhoneFacts = TestPhone(context)
    @Provides fun models(): Catalogue = Catalogue { TestEngines.weights(it) }
    @Provides @SingleIn(AppScope::class) fun shop(context: Context): Shop = TestShop(context)
}

/** What only the tests take from the app. */
@ContributesTo(AppScope::class) interface TestPart { val archive: NotesArchive }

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
        MovableClock.move(context, intent.getLongExtra("minutes", 0)); intent.getStringExtra("say")?.let(TestEar::say); intent.getStringExtra("shop")?.let { TestShop.tell(context, it) }; intent.getStringExtra("drive")?.let { TestDrive.tell(context, it, intent.getIntExtra("left", 4)) }; val graph = (context.applicationContext as DiaryApplication).graph; val tell = intent.getStringExtra("tell"); val answer = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            graph.opening.state.first { it != DiaryOpening.State.Opening }
            // As the system says when the person changes the hour.
            if (intent.getLongExtra("minutes", 0) != 0L) graph.ringing.set()
            val fill = intent.getIntExtra("fill", 0)
            // Years of writing, for the tests of speed.
            if (fill > 0) { val today = graph.clock.today(); val now = graph.clock.now().toEpochMilliseconds(); (graph as TestPart).archive.merge(List(fill) { n -> val i = n + 1; val at = now - i * 8 * 3_600_000L
                ArchivedNote("fill-$i", "# Ден $i\nСпах до късно и отидох на **дълга разходка** в парка, а после *кафе с Ана*.\n- [x] хляб\n- [ ] мляко #разходка", at, LocalDate.fromEpochDays(today.toEpochDays() - i / 3).toString(), writtenAt = at, updatedAt = at, tracker = if (i % 3 == 0) "feeling" else null, level = if (i % 3 == 0) i % 5 + 1 else null, tags = listOf("#разходка")) }) }
            // Two months of somebody who runs every third day, sleeps badly every fifth night and does not like Mondays; and one entry from a year ago.
            if (intent.getBooleanExtra("sixty", false)) { val today = graph.clock.today(); for (ago in 1..60) {
                val day = LocalDate.fromEpochDays(today.toEpochDays() - ago); val run = ago % 3 == 0; val bad = ago % 5 == 0; val level = (4 + (if (run) 1 else 0) - (if (bad) 2 else 0) - (if (day.dayOfWeek == DayOfWeek.MONDAY) 2 else 0)).coerceIn(1, 5)
                graph.notes.save(NoteDraft(day = day, text = if (run) "# Morning run\nCold hands, clear head." else "An ordinary day with a walk.", tags = listOf(if (run) "#sport" else "#walk"), track = Track("feeling", level))); graph.notes.save(NoteDraft(day = day, track = Track("sleep", if (bad) 2 else 4)))
            }; graph.notes.save(NoteDraft(day = LocalDate(today.year - 1, today.month, minOf(today.day, 28)), text = "преди година")) }
            answer.resultData = when (tell) {
                "notes" -> graph.search.search(SearchQuery(to = LocalDate(9999, 1, 1))).first().joinToString("|") { "${it.note.day} ${it.note.time} ${it.note.text}" }
                // Every file that the app has made, by its name.
                "files" -> listOfNotNull(context.dataDir, context.getExternalFilesDir(null), context.externalCacheDir).flatMap { it.walkTopDown().filter { f -> f.isFile } }.joinToString("|") { it.name }
                "given" -> TestEngines.given.joinToString("|")
                "now" -> graph.clock.now().toLocalDateTime(graph.clock.zone()).time.toString()
                "count" -> graph.facts.between(LocalDate(1, 1, 1), LocalDate(9999, 1, 1)).first().values.sumOf { it.notes }.toString()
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
