package com.nmp90.mysimplediary.base

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Duration
import kotlin.time.Instant

/** A clock that moves only when told to. Starts on the day the design shows: Monday, 14 December 2026, 18:45 in Sofia. */
class FakeClock(private var zone: TimeZone = TimeZone.of("Europe/Sofia"), at: LocalDateTime = LocalDateTime(2026, 12, 14, 18, 45)) : DiaryClock {
    private var now = at.toInstant(zone)
    override fun now(): Instant = now
    override fun zone(): TimeZone = zone
    fun set(at: LocalDateTime) { now = at.toInstant(zone) }
    fun advance(by: Duration) { now += by }
    fun travelTo(other: TimeZone) { zone = other }
}
