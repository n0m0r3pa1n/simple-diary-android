package com.nmp90.mysimplediary.ask.impl.domain

import com.google.common.truth.Truth.assertWithMessage
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.insights.api.domain.Span
import kotlinx.datetime.LocalDate
import org.junit.Test

class UnderstandTest {
    /** A Thursday. */
    private val today = LocalDate(2026, 12, 17); private val known = listOf("#work", "@Ana", "#храна", "@Иван")
    private fun ask(t: String, on: LocalDate = today) = Understand.question(t, on, known)
    private fun days(vararg all: Pair<String, String?>) { for ((q, d) in all) assertWithMessage(q).that(ask(q).days?.let { "${it.from}" + if (it.to == it.from) "" else "..${it.to}" }).isEqualTo(d) }

    @Test fun `the time in English`() = days(
        "How did I feel today?" to "2026-12-17", "What did I do yesterday?" to "2026-12-16", "the day before yesterday" to "2026-12-15", "what happened 3 days ago" to "2026-12-14", "two weeks ago" to "2026-11-30..2026-12-06", "a walk 2 months ago" to "2026-10-01..2026-10-31",
        "How did I feel this week?" to "2026-12-14..2026-12-20", "How was last week?" to "2026-12-07..2026-12-13", "Sum up my week" to "2026-12-14..2026-12-20", "in the last 7 days" to "2026-12-11..2026-12-17", "past two weeks" to "2026-12-04..2026-12-17", "over the last 3 months" to "2026-09-18..2026-12-17",
        "this month" to "2026-12-01..2026-12-31", "last month" to "2026-11-01..2026-11-30", "Sum up this year" to "2026-01-01..2026-12-31", "last year" to "2025-01-01..2025-12-31", "in 2024" to "2024-01-01..2024-12-31",
        "at the weekend" to "2026-12-12..2026-12-13", "last weekend" to "2026-12-12..2026-12-13", "on Monday" to "2026-12-14", "last Thursday" to "2026-12-10", "What did I do in November?" to "2026-11-01..2026-11-30", "in May 2025" to "2025-05-01..2025-05-31", "last December" to "2025-12-01..2025-12-31", "in December" to "2026-12-01..2026-12-31",
        "on 3 December" to "2026-12-03", "December 24" to "2025-12-24", "July 4th, 2024" to "2024-07-04", "31st of October" to "2026-10-31",
        "What may I have forgotten?" to null, "When did I march with Ana?" to null, "What worried me about work?" to null, "on 31 February" to null)

    @Test fun `the time in Bulgarian`() = days(
        "Как се чувствах днес?" to "2026-12-17", "Какво правих вчера?" to "2026-12-16", "онзи ден" to "2026-12-15", "какво стана преди 3 дни" to "2026-12-14", "преди две седмици" to "2026-11-30..2026-12-06",
        "Как се чувствах тази седмица?" to "2026-12-14..2026-12-20", "Как мина миналата седмица?" to "2026-12-07..2026-12-13", "Обобщи седмицата ми" to "2026-12-14..2026-12-20", "през последните 7 дни" to "2026-12-11..2026-12-17", "последните три месеца" to "2026-09-18..2026-12-17",
        "този месец" to "2026-12-01..2026-12-31", "миналия месец" to "2026-11-01..2026-11-30", "тази година" to "2026-01-01..2026-12-31", "миналата година" to "2025-01-01..2025-12-31", "лани" to "2025-01-01..2025-12-31", "през 2024" to "2024-01-01..2024-12-31",
        "през уикенда" to "2026-12-12..2026-12-13", "в понеделник" to "2026-12-14", "миналия четвъртък" to "2026-12-10", "в сряда" to "2026-12-16", "в неделята" to "2026-12-13", "Какво правих през ноември?" to "2026-11-01..2026-11-30", "през май 2025" to "2025-05-01..2025-05-31", "миналия декември" to "2025-12-01..2025-12-31",
        "на 3 декември" to "2026-12-03", "24 декември" to "2025-12-24", "4 юли 2024" to "2024-07-04", "май трябва да спра" to null, "Какво ме тревожеше в работата?" to null)

    @Test fun `on a young week the last one is meant by my week`() { assertThat(ask("Sum up my week", LocalDate(2026, 12, 15)).days?.from).isEqualTo(LocalDate(2026, 12, 7)); assertThat(ask("this weekend", LocalDate(2026, 12, 20)).days?.from).isEqualTo(LocalDate(2026, 12, 19)); assertThat(ask("last weekend", LocalDate(2026, 12, 20)).days?.from).isEqualTo(LocalDate(2026, 12, 12)) }
    @Test fun `exact days weeks and months have their numbers counted`() { assertThat(ask("last week").days?.period?.span).isEqualTo(Span.Week); assertThat(ask("in November").days?.period?.span).isEqualTo(Span.Month); assertThat(ask("yesterday").days?.period?.span).isEqualTo(Span.Day); assertThat(ask("last year").days?.period).isNull(); assertThat(ask("last 7 days").days?.period).isNull() }

    @Test fun `what it is about`() {
        for (q in listOf("How did I feel this week?", "Sum up my week", "What did I do yesterday?", "Как се чувствах тази седмица?", "Обобщи седмицата ми", "Какво правих вчера?", "Какво се случи миналия месец?", "Разкажи ми за миналата седмица")) assertWithMessage(q).that(ask(q).about).isEmpty()
        assertThat(ask("What worried me about work?").about).containsExactly("worried", "work"); assertThat(ask("Какво ме тревожеше в работата през ноември?").run { about to days?.from }).isEqualTo(listOf("тревожеше", "работата") to LocalDate(2026, 11, 1))
    }
    @Test fun `tags and people`() {
        ask("What did I do with Ana?").run { assertThat(tags).containsExactly("@Ana"); assertThat(about).isEmpty() }; ask("What did I write about #WORK last week?").run { assertThat(tags).containsExactly("#work"); assertThat(about).isEmpty() }
        assertThat(ask("Какво правих с Иван и #храна?").tags).containsExactly("@Иван", "#храна"); assertThat(ask("nothing about #unknown").tags).containsExactly("#unknown"); assertThat(ask("ana").tags).isEmpty()
    }
    @Test fun `the last time of a feeling`() {
        for (q in listOf("When was I last really happy?", "When was I last happy", "Кога за последно бях щастлива?", "Кога бях щастлив?")) assertWithMessage(q).that(ask(q).run { felt to about }).isEqualTo(setOf(5) to emptyList<String>())
        assertThat(ask("When was the last time I felt terrible?").felt).containsExactly(1, 2); assertThat(ask("Was I happy last week?").run { felt to days?.from }).isEqualTo(emptySet<Int>() to LocalDate(2026, 12, 7)); assertThat(ask("What makes me happy?").felt).isEmpty()
    }
}
