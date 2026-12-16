package com.nmp90.mysimplediary.notes.impl.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FindingTest {
    @Test fun `a long entry is shown around the found word`() {
        val long = "начало " + "думи ".repeat(60) + "ябълка " + "още ".repeat(60); val f = Finding("ябъл"); val s = f.snippet(long)
        assertThat(s).startsWith("…"); assertThat(s).endsWith("…"); assertThat(s.length).isLessThan(145); assertThat(f.marks(s).map { s.substring(it) }).containsExactly("ябъл")
        assertThat(Finding("начало").snippet(long)).startsWith("начало думи"); assertThat(Finding("").snippet("кратко")).isEqualTo("кратко"); assertThat(Finding("няма").snippet(long)).startsWith("начало")
    }
    @Test fun `only beginnings of words are marked`() { val f = Finding("ан"); assertThat(f.marks("Ана и банан, АНИ")).containsExactly(0..1, 13..14); assertThat(Finding("a b").match).isEqualTo("\"a*\" \"b*\""); assertThat(Finding("!!").nothing).isTrue() }
}
