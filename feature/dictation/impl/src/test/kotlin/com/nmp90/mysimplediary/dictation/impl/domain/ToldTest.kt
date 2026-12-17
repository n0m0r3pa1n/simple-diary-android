package com.nmp90.mysimplediary.dictation.impl.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ToldTest {
    @Test fun `a pause ends a sentence and the next begins with a capital letter`() { var t = ""; for (s in listOf("слязох пеша до реката", " и седнах на пейката ", "беше тихо")) t = Told.add(t, s); assertThat(t).isEqualTo("Слязох пеша до реката. И седнах на пейката. Беше тихо.") }
    @Test fun `what is marked already stays as it is`() { assertThat(Told.add("", "How are you?")).isEqualTo("How are you?"); assertThat(Told.add("Видях Ана,", "после Иван")).isEqualTo("Видях Ана, после Иван."); assertThat(Told.add("Край.\n", "ново")).isEqualTo("Край.\nНово."); assertThat(Told.add("а.", "  ")).isEqualTo("а.") }
    @Test fun `words that may change have no full stop`() { assertThat(Told.maybe("", "супа с")).isEqualTo("Супа с"); assertThat(Told.maybe("Ден.", "супа")).isEqualTo("Супа"); assertThat(Told.maybe("Ден,", "супа")).isEqualTo("супа") }
    @Test fun `telling goes on under what is there`() { assertThat(Told.after("Сутрин. \n")).isEqualTo("Сутрин.\n\n"); assertThat(Told.after("  ")).isEmpty() }
}
