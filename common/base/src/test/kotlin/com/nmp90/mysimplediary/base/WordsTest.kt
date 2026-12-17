package com.nmp90.mysimplediary.base

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Test

class WordsTest {
    @Test fun `words that say the same are the same`() {
        val a: List<Words> = listOf(Words.Plain("x"), Words.Time(LocalTime(21, 30)), Words.Together(listOf(Words.Plain("x"))), Words.Res(1, listOf(Words.Plain("x"))))
        assertThat(a).isEqualTo(listOf(Words.Plain("x"), Words.Time(LocalTime(21, 30)), Words.Together(listOf(Words.Plain("x"))), Words.Res(1, listOf(Words.Plain("x"))))); assertThat(a.toSet()).hasSize(4)
        assertThat((a[1] as Words.Time).time.hour).isEqualTo(21); assertThat((a[2] as Words.Together).parts).hasSize(1); assertThat((a[3] as Words.Res).run { id to args.size }).isEqualTo(1 to 1)
    }
    @Test fun `words about days and numbers`() { val day = LocalDate(2026, 12, 14); assertThat(Words.Many(1, 3)).isEqualTo(Words.Many(1, 3, listOf(3))); assertThat(Words.Many(1, 3).run { id to count }).isEqualTo(1 to 3); assertThat(listOf(Words.Weekday(day).day, Words.Day(day).day)).containsExactly(day, day); assertThat(Words.Weekday(day)).isNotEqualTo(Words.Day(day)) }
}
