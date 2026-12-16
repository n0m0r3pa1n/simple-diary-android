package com.nmp90.mysimplediary.notes.impl.domain

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class TagsTest {
    @Test fun `tags are found where people write them`() {
        val cases = mapOf("Бягах #sport, после (#friends) с @Ана." to listOf("#sport", "#friends", "@Ана"), "#първи ред\n#2026-цели" to listOf("#първи", "#2026-цели"), "#Sport и #sport" to listOf("#Sport"), "#дълъг-таг_2!" to listOf("#дълъг-таг_2"), "#тире- край" to listOf("#тире"))
        for ((text, tags) in cases) assertWithMessage(text).that(Tags.inText(text)).isEqualTo(tags)
    }
    @Test fun `what only looks like a tag is not one`() { for (t in listOf("# Заглавие", "## Под", "#1 място", "a#b", "ana@mail.bg", "https://x.bg/#част", "`#код`", "```\n#код\n```", "[линк](#котва)", "##двойно", "&#39;", "# ", "@", "#_")) assertWithMessage(t).that(Tags.inText(t)).isEmpty() }
    @Test fun `a typed tag is put in order`() { for ((typed, tag) in mapOf("sport" to "#sport", " #дълга разходка " to "#дълга-разходка", "@Ана Мария" to "@Ана-Мария", "##x" to "#x", "#c++" to "#c", "" to null, "#" to null, "12" to null, "@ " to null)) assertWithMessage(typed).that(Tags.clean(typed)).isEqualTo(tag) }
    @Test fun `a known spelling wins and nothing repeats`() = assertThat(Tags.together(listOf("#Спорт", "море"), "пак #СПОРТ и @ана", listOf("#спорт", "@Ана"))).isEqualTo(listOf("#спорт", "#море", "@Ана"))

    @Test fun `a long entry is shown around the found word`() {
        val long = "начало " + "думи ".repeat(60) + "ябълка " + "още ".repeat(60); val f = Finding("ябъл"); val s = f.snippet(long)
        assertThat(s).startsWith("…"); assertThat(s).endsWith("…"); assertThat(s.length).isLessThan(145); assertThat(f.marks(s).map { s.substring(it) }).containsExactly("ябъл")
        assertThat(Finding("начало").snippet(long)).startsWith("начало думи"); assertThat(Finding("").snippet("кратко")).isEqualTo("кратко"); assertThat(Finding("няма").snippet(long)).startsWith("начало")
    }
    @Test fun `only beginnings of words are marked`() { val f = Finding("ан"); assertThat(f.marks("Ана и банан, АНИ")).containsExactly(0..1, 13..14); assertThat(Finding("a b").match).isEqualTo("\"a*\" \"b*\""); assertThat(Finding("!!").nothing).isTrue() }
}
