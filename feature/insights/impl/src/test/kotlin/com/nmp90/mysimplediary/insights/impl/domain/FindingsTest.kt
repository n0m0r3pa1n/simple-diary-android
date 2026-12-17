package com.nmp90.mysimplediary.insights.impl.domain

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.junit.Test
import kotlin.time.Instant

class FindingsTest {
    private val today = LocalDate(2026, 12, 14); private var id = 0L
    private fun day(ago: Int) = today.minus(ago, DateTimeUnit.DAY)
    private fun note(day: LocalDate, text: String = "", track: Track? = null, vararg tags: String) = Note(++id, day, null, text, tags.toList(), track, changed = Instant.fromEpochMilliseconds(0))
    private fun felt(ago: Int, level: Int, vararg tags: String) = note(day(ago), "", Track("feeling", level), *tags)
    private fun slept(ago: Int, level: Int) = note(day(ago), "", Track("sleep", level))
    private fun look(vararg notes: List<Note>, hidden: Set<String> = emptySet()) = Findings.look(Diary(notes.toList().flatten(), today), hidden)
    private inline fun <reified T : Finding> List<Finding>.only() = filterIsInstance<T>()

    // ----- numbers
    @Test fun `days in a row end today or yesterday and break on a gap`() {
        fun streak(vararg ago: Int) = Count.numbers(Diary(ago.map { note(day(it), "а") }, today)).streak
        assertThat(streak()).isEqualTo(0); assertThat(streak(0, 1, 2)).isEqualTo(3); assertThat(streak(1, 2)).isEqualTo(2); assertThat(streak(2, 3)).isEqualTo(0); assertThat(streak(0, 2, 3)).isEqualTo(1); assertThat(streak(0, 0, 1)).isEqualTo(2)
    }
    @Test fun `entries of this month and all words`() { Count.numbers(Diary(listOf(note(today, "# Ден\n**едно** две-три, can't 4"), note(LocalDate(2026, 12, 1), "пет"), note(LocalDate(2026, 11, 30), "шест седем"), note(LocalDate(2025, 12, 5), "- [x] осем")), today)).run { assertThat(entriesThisMonth).isEqualTo(2); assertThat(words).isEqualTo(9) } }
    @Test fun `faces of this month`() { assertThat(Count.faces(Diary(listOf(felt(0, 5), felt(0, 5), felt(1, 2), felt(20, 1), slept(0, 3)), today), "feeling")).containsExactly(0, 1, 0, 0, 2).inOrder() }
    @Test fun `a day that was not marked is a gap and not a zero`() { val chart = Count.chart(Diary(listOf(felt(0, 4), felt(0, 5), felt(29, 1), felt(30, 1), note(day(3), "без лице")), today), "feeling"); assertThat(chart).hasSize(30); assertThat(chart.last()).isEqualTo(today to 4.5); assertThat(chart.first().second).isEqualTo(1.0); assertThat(chart.count { it.second != null }).isEqualTo(2); assertThat(Count.mostly(chart)).isNull(); assertThat(Count.mostly(List(5) { today to 4.0 })).isEqualTo(4) }

    // ----- each bound: just below, exactly on it, and above
    @Test fun `sleep and feeling`() {
        fun days(good: Int, bad: Int, g: Int = 4, b: Int = 3) = look(List(good) { felt(it, g) } + List(good) { slept(it, 4) }, List(bad) { felt(20 + it, b) } + List(bad) { slept(20 + it, 2) }).only<Finding.Sleep>()
        assertThat(days(5, 4)).isEmpty(); assertThat(days(4, 5)).isEmpty(); days(5, 5).single().run { assertThat(good).isEqualTo(Side(5, 4.0)); assertThat(bad).isEqualTo(Side(5, 3.0)); assertThat(days).hasSize(5) }; assertThat(days(6, 6, 4, 4)).isEmpty()
        // A night that was neither good nor bad says nothing.
        assertThat(look(List(10) { felt(it, if (it < 5) 5 else 1) }, List(10) { slept(it, 3) }).only<Finding.Sleep>()).isEmpty()
    }
    @Test fun `half a face is enough, less is not`() {
        fun with(levels: List<Int>) = look(levels.mapIndexed { i, l -> felt(i, l, "#sport") }, List(10) { felt(20 + it, 3) }).only<Finding.Tag>()
        assertThat(with(listOf(4, 4, 4, 3, 3, 3)).single().with).isEqualTo(Side(6, 3.5)); assertThat(with(listOf(4, 4, 3, 3, 3))).isEmpty(); assertThat(with(listOf(4, 4, 4, 4))).isEmpty(); assertThat(with(listOf(2, 2, 2, 2, 2)).single().with.average).isEqualTo(2.0)
        assertThat(look(List(8) { felt(it, 5, "#sport") }, List(4) { felt(20 + it, 1) }).only<Finding.Tag>()).isEmpty()
    }
    @Test fun `the strongest tag is first and people count as well`() { val all = look(List(5) { felt(it, 4, "#walk") }, List(5) { felt(10 + it, 5, "@Ана") }, List(8) { felt(40 + it, 2) }).only<Finding.Tag>(); assertThat(all.map { it.tag }).containsExactly("@Ана", "#walk").inOrder() }
    @Test fun `the hardest weekday`() {
        fun weeks(n: Int, monday: Int, others: Int = 4) = look((0 until n * 7).map { felt(it, if (day(it).dayOfWeek == DayOfWeek.MONDAY) monday else others) }).only<Finding.Weekday>()
        assertThat(weeks(3, 1)).isEmpty(); weeks(4, 3).single().run { assertThat(hardest).isEqualTo(DayOfWeek.MONDAY); assertThat(week).hasSize(7); assertThat(days).hasSize(4) }; assertThat(weeks(5, 4)).isEmpty(); assertThat(weeks(5, 5)).isEmpty()
    }
    @Test fun `this month and the one before`() { fun months(a: Int, b: Int, x: Int = 4, y: Int = 3) = look(List(a) { felt(it, x) }, List(b) { felt(14 + it, y) }).only<Finding.Month>()
        assertThat(months(4, 5)).isEmpty(); assertThat(months(5, 4)).isEmpty(); months(5, 5).single().run { assertThat(now).isEqualTo(Side(5, 4.0)); assertThat(before.average).isEqualTo(3.0); assertThat(month).isEqualTo(LocalDate(2026, 12, 1)) }; assertThat(months(5, 5, 3, 3)).isEmpty() }
    @Test fun `somebody who is there more this month`() { fun ana(now: Int, before: Int) = look(List(now) { note(day(it % 14), "а", null, "@Ана") }, List(before) { note(day(14 + it), "а", null, "@Ана") }).only<Finding.Person>()
        assertThat(ana(4, 0)).isEmpty(); assertThat(ana(5, 3)).isEmpty(); ana(5, 2).single().run { assertThat(now).isEqualTo(5); assertThat(before).isEqualTo(2) }; assertThat(ana(14, 9)).hasSize(1) }
    @Test fun `what one writes about most`() { fun walks(n: Int, other: Int) = look(List(n) { note(day(it), "а", null, "#walk") }, List(other) { note(day(it), "а", null, "#food", "@Ана") }).only<Finding.Theme>()
        assertThat(walks(4, 1)).isEmpty(); walks(5, 1).single().run { assertThat(tag).isEqualTo("#walk"); assertThat(top).containsExactly("#walk" to 5, "#food" to 1).inOrder() }; assertThat(walks(6, 6)).isEmpty() }
    @Test fun `what is hidden never comes back, and an empty diary says nothing`() { val notes = List(5) { felt(it, 5, "#sport") } + List(5) { felt(20 + it, 2) }; assertThat(look(notes).map { it.id }).contains("tag:#sport"); assertThat(look(notes, hidden = setOf("tag:#sport")).map { it.id }).doesNotContain("tag:#sport"); assertThat(look()).isEmpty() }
    @Test fun `entries for days to come are not counted`() { assertThat(Diary(listOf(note(LocalDate(2027, 1, 1), "утре")), today).notes).isEmpty() }
    @Test fun `ten years are counted in a moment`() { val r = kotlin.random.Random(1); val notes = List(10_000) { felt(it % 3650, r.nextInt(1, 6), "#t${r.nextInt(60)}", "@p${r.nextInt(20)}") }; val took = kotlin.time.measureTime { look(notes) }; assertWithMessage("$took").that(took.inWholeMilliseconds).isLessThan(10_000) }
}
