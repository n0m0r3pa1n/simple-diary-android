package com.nmp90.mysimplediary.editor.impl.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.random.Random

class DifferenceTest {
    private fun missing(old: String, now: String) = Difference.missing(old, now).map { old.substring(it) }
    @Test fun `what is gone is marked in whole pieces`() { assertThat(missing("а б в г", "а г")).containsExactly("б в"); assertThat(missing("спах до късно. Кафе с Ана.", "спах до късно.")).containsExactly("Кафе с Ана."); assertThat(missing("а б", "а б в")).isEmpty(); assertThat(missing("а\nб  в", "")).containsExactly("а\nб  в"); assertThat(missing("", "а")).isEmpty() }
    @Test fun `moved and repeated words`() { assertThat(missing("а а а", "а а")).hasSize(1); assertThat(missing("едно две три", "три едно две")).containsExactly("три") }
    @Test fun `a very long text is compared more roughly but at once`() { val r = Random(1); val old = List(9_000) { "дума${r.nextInt(500)}" }; val took = kotlin.time.measureTime { assertThat(missing((old + "изчезнала").joinToString(" "), old.shuffled(r).joinToString(" "))).containsExactly("изчезнала") }; assertThat(took.inWholeMilliseconds).isLessThan(3_000) }
    @Test fun `words are counted`() { assertThat(Difference.words(" а  б\nв ")).isEqualTo(3); assertThat(Difference.words("")).isEqualTo(0) }
}
