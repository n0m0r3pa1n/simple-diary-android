package com.nmp90.mysimplediary.reminders.impl.domain

import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import kotlin.time.Instant

/** Sets the bell again after every change and after every ring, and decides whether to say anything. */
@Inject @ContributesIntoSet(AppScope::class)
class Ringing(private val reminders: Reminders, private val notes: NotesRepository, private val clock: DiaryClock, private val bell: Bell, private val nudge: Nudge) : StartTask {
    override suspend fun run() = reminders.daily.collect { set() }

    /** Also after a restart of the phone, an update, and a change of the hour or the zone. */
    suspend fun set() { val at = Schedule.next(reminders.daily.first(), clock.now(), clock.zone()); if (at == null) bell.silence() else bell.ring(at) }

    /** The moment that was [planned] has come. */
    suspend fun rang(planned: Instant) {
        val r = reminders.daily.first(); val written = r.skipWritten && notes.ofDay(clock.today()).first().isNotEmpty()
        if (r.on && !written && !Schedule.tooLate(planned, clock.now())) nudge.show(); set()
    }
}
