package com.nmp90.mysimplediary.base

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The only source of "now". Tests and the end-to-end build put their own in its place. */
interface DiaryClock {
    fun now(): Instant
    fun zone(): TimeZone

    fun today(): LocalDate = dayOf(now())
    fun dayOf(moment: Instant): LocalDate = moment.toLocalDateTime(zone()).date

    /** Today, and the next day as soon as it begins. Looks again every minute, because the person may change the time or the zone. */
    fun days(): Flow<LocalDate> = flow {
        while (true) {
            val day = today()
            emit(day)
            val left = day.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone()) - now()
            delay(minOf(left, 1.minutes).coerceAtLeast(10.milliseconds))
        }
    }.distinctUntilChanged()
}

class SystemDiaryClock : DiaryClock {
    override fun now(): Instant = Clock.System.now()
    override fun zone(): TimeZone = TimeZone.currentSystemDefault()
}
