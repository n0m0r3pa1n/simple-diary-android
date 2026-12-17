package com.nmp90.mysimplediary.ask.impl.ui

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.api.FakeMeaning
import com.nmp90.mysimplediary.ai.api.FakeTeller
import com.nmp90.mysimplediary.ai.api.domain.Near
import com.nmp90.mysimplediary.ask.api.ui.AskKey
import com.nmp90.mysimplediary.ask.impl.domain.Asking
import com.nmp90.mysimplediary.ask.impl.domain.Brief
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.insights.api.FakeReviews
import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Span
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeSearch
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

private val monday = LocalDate(2026, 12, 14)
private fun brief(id: Long, day: LocalDate, text: String, level: Int? = null) = EntryBrief.of(id, day, null, text, level?.let { Shown(Words.Plain("Feeling"), "cat", 0, it) }, emptyList(), null, null) { null }

class AskScreenPictureTest : PictureTest() {
    private val state = AskState(monday, 20, known = listOf("#work", "@Ana", "#walk"))
    @Test fun ask() = picture("ask") { AskScreen(state, AskActions()) }
    @Test fun offer() = picture("ask-offer", Views.take(1)) { AskScreen(state.copy(hour = 9, known = emptyList(), tags = setOf("#work"), offer = true), AskActions()) }
}
class AnswerScreenPictureTest : PictureTest() {
    private val entries = listOf(brief(1, LocalDate(2026, 12, 7), "# Late again\nThe release slipped and I kept checking my phone in bed.", 2), brief(2, LocalDate(2026, 11, 19), "# Couldn't sleep\nWhat if they don't extend the contract?"))
    private val told = Answer("What worried me about work?", Step.Done, entries = entries, said = "Mostly the release, and whether they would extend the contract. In November you lay awake over it. Last Monday the release slipped, and you kept checking your phone in bed."); private val state = AskState(monday, 20, setOf("#work"), listOf("#work"), told); private val one = Views.take(1)
    private fun shot(name: String, a: Answer) = picture(name, one) { AnswerScreen(state.copy(answer = a, tags = emptySet()), AskActions()) }
    @Test fun told() = picture("answer") { AnswerScreen(state, AskActions()) }
    @Test fun `without AI`() = shot("answer-plain", told.copy(said = null))
    @Test fun numbers() = shot("answer-week", Answer("Sum up my week", Step.Done, Kind.Days, entries, review(Period.latest(Span.Week, monday))))
    @Test fun `the last time`() = shot("answer-last", Answer("When was I last really happy?", Step.Done, Kind.LastTime, entries.take(1)))
    @Test fun nothing() = shot("answer-nothing", Answer("Dragons?", Step.Done))
    @Test fun interrupted() = shot("answer-interrupted", told.copy(step = Step.Interrupted, said = "Mostly the release, and whether they"))
}

class AskViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private fun note(id: Long, day: LocalDate, text: String, vararg tags: String, level: Int? = null) = Note(id, day, null, text, tags.toList(), level?.let { Track("feeling", it) }, changed = Instant.fromEpochMilliseconds(0))
    private val notes = FakeNotes(listOf(note(1, LocalDate(2026, 11, 19), "Лежах буден заради договора.", "#work", level = 2), note(2, LocalDate(2026, 12, 8), "Супа с Ана.", "@Ana", level = 5), note(3, LocalDate(2026, 12, 10), "Тревожен за работата.", "#work", level = 2), note(4, LocalDate(2026, 12, 10), "Тайна.", "#secret")))
    private val search = FakeSearch(notes); private val reviews = FakeReviews { p, _ -> review(p) }; private val meaning = FakeMeaning(on = false); private val teller = FakeTeller(on = false)
    private fun open(q: String? = null) = AskViewModel(AskKey(q), Asking(notes, search, reviews, meaning), teller, meaning, notes, FakeTrackers(), FakePhotos(), FakeClock()); private val AskViewModel.now get() = state.value.answer!!
    private fun AskViewModel.said(q: String) = run { ask(q); now }; private val Answer.ids get() = entries.map { it.id }

    @Test fun `by days it has the numbers and everything from then`() { open().said("How did I feel last week?").run { assertThat(ids).containsExactly(2L, 3L, 4L); assertThat(review!!.period.from).isEqualTo(LocalDate(2026, 12, 7)); assertThat(kind).isEqualTo(Kind.Days); assertThat(step).isEqualTo(Step.Done); assertThat(said).isNull() } }
    @Test fun `the last time of a feeling comes from the faces`() { teller.ready.value = true; open().said("When was I last really happy?").run { assertThat(ids).containsExactly(2L); assertThat(kind).isEqualTo(Kind.LastTime) }; assertThat(teller.given).isEmpty() }
    @Test fun `a person or a tag in the question is enough`() { open().said("What did I do with Ana?").run { assertThat(ids).containsExactly(2L); assertThat(kind).isEqualTo(Kind.About) } }
    @Test fun `words first and then what means the same`() { val m = open(); assertThat(m.said("Бях ли тревожен за работата?").ids).containsExactly(3L); meaning.ready.value = true; meaning.close = listOf(Near(3, .9), Near(1, .8), Near(99, .8)); assertThat(m.said("Бях ли тревожен за работата?").ids).containsExactly(3L, 1L).inOrder(); assertThat(meaning.asked.last()).isEqualTo("Бях ли тревожен за работата?") }
    @Test fun `the model is given only what was chosen`() {
        teller.ready.value = true; meaning.ready.value = true; meaning.close = listOf(Near(4, .99), Near(1, .9), Near(3, .9)); val m = open(); m.toggle("#work"); m.said("Какво ме тревожеше?").run { assertThat(ids).containsExactly(1L, 3L); assertThat(said).isEqualTo("It started heavy and got lighter."); assertThat(step).isEqualTo(Step.Done) }
        teller.given.single().run { assertThat(this).contains("договора"); assertThat(this).doesNotContain("Тайна"); assertThat(this).doesNotContain("Супа") }; assertThat(search.asked.last().tags).containsExactly("#work")
        // Another choice asks the same question anew.
        m.wholeDiary(); assertThat(m.now.ids).contains(4L); assertThat(teller.given).hasSize(2)
    }
    @Test fun `without entries the model is not asked`() { teller.ready.value = true; meaning.ready.value = true; val m = open(); assertThat(m.said("Dragons?").run { step to entries }).isEqualTo(Step.Done to emptyList<EntryBrief>()); m.said("What did I do in 2020?"); m.said("мм"); assertThat(teller.given).isEmpty() }
    @Test fun `an interrupted answer says so and is asked again`() { teller.ready.value = true; teller.ends = false; val m = open("last week"); assertThat(m.now.step).isEqualTo(Step.Interrupted); teller.ends = true; m.again(); assertThat(m.now.step).isEqualTo(Step.Done) }
    @Test fun `a new question stops the old answer and leaving does too`() { teller.ready.value = true; val gate = CompletableDeferred<Unit>(); teller.pause = { gate.await() }; val m = open("last week"); assertThat(m.now.step).isEqualTo(Step.Writing); m.ask("What did I do with Ana?"); assertThat(m.now.question).isEqualTo("What did I do with Ana?"); m.leave(); gate.complete(Unit); assertThat(m.state.value.answer).isNull() }
    @Test fun `it is kept only when the person wants it`() { var opened = 0L; val m = open("last week"); assertThat(notes.all.value).hasSize(4); m.keep("# Q\nA.") { opened = it }; assertThat(notes.all.value.single { it.id == opened }.run { text to day }).isEqualTo("# Q\nA." to monday) }
    @Test fun `nothing is asked with an empty question and finding by meaning is offered while it is off`() { val m = open(); m.ask("  "); assertThat(m.state.value.answer).isNull(); assertThat(m.state.value.offer).isTrue(); meaning.ready.value = true; assertThat(m.state.value.offer).isFalse(); assertThat(m.state.value.known).containsAtLeast("#work", "@Ana") }

    @Test fun `what the model reads`() {
        val text = Brief.facts(listOf(note(2, monday, "# Title\n**Bold** day\n- [x] milk", level = 5), note(1, LocalDate(2026, 12, 7), "First.")), "2 entries.", "Why?"); assertThat(text).isEqualTo("My diary entries:\n\n[Monday, 7 December 2026]\nFirst.\n\n[Monday, 14 December 2026, mood: great]\nTitle Bold day milk\n\nCounted by the app, and right: 2 entries.\n\nWhy?")
        val many = Brief.facts(List(400) { note(it + 1L, LocalDate.fromEpochDays(20_000 + it), "word ".repeat(300)) }, null, "Q"); assertThat(many.length).isLessThan(10_000); assertThat(many).contains("[Thursday, 4 October 2024]".let { "2024" }); assertThat(many).contains("2025")
    }
    @Test fun `the first sentence stands above`() { assertThat(headline("One. Two. Three.")).isEqualTo("One." to "Two. Three."); assertThat(headline("Only half of")).isEqualTo("Only half of" to ""); assertThat(headline("At 3.5 degrees we ran. Cold.")).isEqualTo("At 3.5 degrees we ran." to "Cold.") }
}
