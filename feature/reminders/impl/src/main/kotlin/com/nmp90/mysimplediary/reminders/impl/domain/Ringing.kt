package com.nmp90.mysimplediary.reminders.impl.domain

import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** Sets the bell again after every change and after every ring, and decides whether to say anything. */
@Inject @ContributesIntoSet(AppScope::class)
class Ringing(private val reminders: Reminders, private val notes: NotesRepository, private val clock: DiaryClock, private val bell: Bell, private val nudge: Nudge) : StartTask {
    override suspend fun run() = reminders.all.collect { set() }

    /** Also after a restart of the phone, an update, and a change of the hour or the zone. */
    suspend fun set() { val at = next(clock.now()); if (at == null) bell.silence() else bell.ring(at) }

    /** The moment that was [planned] has come. */
    suspend fun rang(planned: Instant) {
        // Those whose hour has come since the plan was made. After another hour or zone was set, the plan may be of none.
        val due = reminders.all.first().filter { r -> Schedule.next(r, planned - 1.milliseconds, clock.zone())?.let { it <= clock.now() } == true }
        val written = due.all { it.skipWritten } && notes.ofDay(clock.today()).first().isNotEmpty()
        if (due.isNotEmpty() && !written && !Schedule.tooLate(planned, clock.now())) nudge.show(); set()
    }
    private suspend fun next(now: Instant) = reminders.all.first().mapNotNull { Schedule.next(it, now, clock.zone()) }.minOrNull()
}
