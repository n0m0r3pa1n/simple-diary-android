package com.nmp90.mysimplediary.base

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class DiaryClockTest {
    private val clock = FakeClock(at = LocalDateTime(2026, 12, 14, 23, 59, 30))

    @Test fun `the day follows the zone`() {
        assertThat(clock.today()).isEqualTo(LocalDate(2026, 12, 14))
        clock.travelTo(TimeZone.of("Asia/Tokyo"))
        assertThat(clock.today()).isEqualTo(LocalDate(2026, 12, 15))
    }

    @Test fun `a new day arrives at midnight and only once`() = runTest {
        clock.days().test {
            assertThat(awaitItem()).isEqualTo(LocalDate(2026, 12, 14))
            clock.advance(31.seconds); assertThat(awaitItem()).isEqualTo(LocalDate(2026, 12, 15))
            clock.advance(5.minutes); testScheduler.advanceTimeBy(5.minutes); expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun `the day is right when the clocks change`() {
        clock.set(LocalDateTime(2026, 3, 29, 4, 30)); assertThat(clock.today()).isEqualTo(LocalDate(2026, 3, 29))
        clock.set(LocalDateTime(2026, 10, 25, 3, 30)); assertThat(clock.today()).isEqualTo(LocalDate(2026, 10, 25))
    }

    @Test fun `the system clock tells the time and the zone of the phone`() { assertThat(SystemDiaryClock().now() > FakeClock(at = LocalDateTime(2020, 1, 1, 0, 0)).now()).isTrue(); assertThat(SystemDiaryClock().zone()).isEqualTo(TimeZone.currentSystemDefault()) }
    @Test fun `files and work have their own threads`() = assertThat(DiaryDispatchers().run { io === work }).isFalse()

    @Test fun `outcome keeps the reason`() {
        assertThat(Outcome.Done(2).map { it * 2 }).isEqualTo(Outcome.Done(4))
        val failed: Outcome<Int> = Outcome.Failed(Outcome.Reason.NoSpace)
        assertThat(failed.map { it * 2 }).isEqualTo(failed)
    }

    @Test fun `the same words are equal`() { assertThat(Words.Res(1, listOf(Words.Plain("Sage")))).isEqualTo(Words.Res(1, listOf(Words.Plain("Sage")))); assertThat(Words.Res(1)).isNotEqualTo(Words.Res(2)) }
}
