package com.nmp90.mysimplediary.ai.impl.domain

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.impl.FakePhone
import com.nmp90.mysimplediary.notes.api.domain.Note
import kotlinx.datetime.LocalDate
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Instant

class ClosenessTest {
    private fun note(text: String) = Note(1, LocalDate(2026, 12, 14), null, text, changed = Instant.fromEpochMilliseconds(0)); private fun at(angle: Double) = FloatArray(64).also { it[0] = cos(angle).toFloat(); it[1] = sin(angle).toFloat() }
    private fun read(vararg angles: Double) = Read(0, angles.map { Closeness.small(at(it)) })

    @Test fun `an entry is read whole and by parts, each with its title`() = assertThat(Closeness.texts(note("# Late\nThe **release** slipped and nobody knew why. Ok. I kept checking my phone in bed until two in the morning.")))
        .containsExactly("title: none | text: Late. The release slipped and nobody knew why. Ok. I kept checking my phone in bed until two in the morning.", "title: none | text: Late. The release slipped and nobody knew why. Ok.", "title: none | text: Late. I kept checking my phone in bed until two in the morning.").inOrder()
    @Test fun `a short entry is read once and an empty one not at all`() { assertThat(Closeness.texts(note("Супа с Ана."))).containsExactly("title: none | text: Супа с Ана."); assertThat(Closeness.texts(note(""))).isEmpty(); assertThat(Closeness.texts(note("![](photo:1)"))).isEmpty(); assertThat(Closeness.texts(note("дума. ".repeat(9_000))).size).isAtMost(41) }
    @Test fun `little is lost when the numbers are made small`() { val v = FloatArray(768) { sin(it * .7).toFloat() / 19.6f }; assertThat(Closeness.between(v, Closeness.small(v))).isWithin(.01).of(1.0); assertThat(Closeness.between(v, ByteArray(768))).isEqualTo(0.0); assertThat(Closeness.small(FloatArray(3)).toList()).containsExactly(0.toByte(), 0.toByte(), 0.toByte()) }
    @Test fun `the closest first and nothing that is about something else`() {
        val read = mapOf(1L to read(.1), 2L to read(1.5, .3), 3L to read(.9), 4L to read(), 5L to read(.7)); val q = at(0.0)
        assertThat(Closeness.rank(q, read, null, 8).map { it.note }).containsExactly(1L, 2L).inOrder(); assertThat(Closeness.rank(q, read, setOf(2, 3), 8).map { it.note }).containsExactly(2L); assertThat(Closeness.rank(q, read, null, 1)).hasSize(1); assertThat(Closeness.rank(q, read, setOf(3), 8)).isEmpty()
    }
    @Test fun `the stamp changes with the words`() { assertThat(Closeness.stamp("а")).isEqualTo(Closeness.stamp("а")); assertThat(Closeness.stamp("а")).isNotEqualTo(Closeness.stamp("б")) }
    @Test fun `which phone can do what`() {
        assertThat(FakePhone().unfit(Helper.Answers)).isNull(); assertThat(FakePhone(memory = 7_400_000_000).unfit(Helper.Answers)).isNull(); assertThat(FakePhone(memory = 5_700_000_000).unfit(Helper.Answers)).isEqualTo(HelperState.Why.Phone); assertThat(FakePhone(memory = 5_700_000_000).unfit(Helper.Meaning)).isNull()
        assertThat(FakePhone(known = false).unfit(Helper.Meaning)).isEqualTo(HelperState.Why.Phone); assertThat(FakePhone(language = "bg").unfit(Helper.Answers)).isEqualTo(HelperState.Why.Language); assertThat(FakePhone(language = "bg").unfit(Helper.Meaning)).isNull()
    }
}
