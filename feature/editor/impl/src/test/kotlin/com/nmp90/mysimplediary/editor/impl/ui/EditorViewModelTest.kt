package com.nmp90.mysimplediary.editor.impl.ui

import androidx.lifecycle.ViewModelStore
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeLetters
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.editor.impl.data.StoredQuestions
import com.nmp90.mysimplediary.editor.impl.domain.Asked
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeTrash
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import kotlinx.coroutines.CoroutineScope
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val today = LocalDate(2026, 12, 14); private val clock = FakeClock(); private val letters = FakeLetters(); private val trackers = FakeTrackers(); private val photos = FakePhotos(); private val plus = FakePlus(); private val questions = StoredQuestions(InMemoryPreferences())
    private val notes = FakeNotes(listOf(Note(7, LocalDate(2026, 12, 13), null, "# Ден\nс #Sport", listOf("#sport", "#walk", "@Ana"), Track("sleep", 4), "color:sage", "caveat", changed = clock.now())), clock); private val trash = FakeTrash(notes)
    private val store = ViewModelStore()
    private fun open(key: EditorKey = EditorKey(), name: String = "n1") = EditorViewModel(key, name, notes, trash, letters, trackers, questions, photos, plus, clock, CoroutineScope(main.dispatcher)).also { store.put(name, it) }
    private val EditorViewModel.now get() = state.value!!
    private fun entry(id: Long) = notes.all.value.single { it.id == id }
    /** The day of the screen never ends on its own, so the tests close it. */
    private fun test(body: suspend TestScope.() -> Unit) = runTest(main.dispatcher) { try { body() } finally { store.clear(); runCurrent() } }

    @Test fun `what is typed is written while typing`() = test {
        val m = open(); assertThat(m.now.run { listOf(day, blank, fresh) }).isEqualTo(listOf(today, true, true)); for (i in 1..20) { m.type("х".repeat(i)); advanceTimeBy(100) }
        assertThat(notes.all.value).hasSize(2); assertThat(entry(8).text.length).isAtLeast(15); advanceTimeBy(1_000); assertThat(entry(8).text).isEqualTo("х".repeat(20)); assertThat(m.now.blank).isFalse()
    }
    @Test fun `nothing is made until there is something`() = test { val m = open(); m.type(" "); m.toggle("#walk"); advanceTimeBy(1_000); assertThat(notes.all.value).hasSize(1); m.type("ден"); advanceTimeBy(1_000); assertThat(entry(8).run { text to tags }).isEqualTo("ден" to listOf("#walk")) }
    @Test fun `what another screen changed is told also to a page that opens a moment later`() = test {
        val m = open(); m.type("втори"); advanceTimeBy(1_000); runCurrent(); notes.save(NoteDraft(8, text = "първи")); runCurrent(); val told = ArrayList<String>(); backgroundScope.launch { m.outside.collect { told += it } }; runCurrent(); assertThat(told).containsExactly("първи")
        notes.save(NoteDraft(8, text = "трети")); runCurrent(); assertThat(told).containsExactly("първи", "трети").inOrder(); m.type("трети и още"); assertThat(m.outside.first()).isEqualTo("трети и още")
    }
    @Test fun `leaving the app writes at once`() = test { val m = open(); m.type("почти"); m.flush(); runCurrent(); assertThat(entry(8).text).isEqualTo("почти") }
    @Test fun `closing the screen writes at once and takes away an empty entry`() = test { open(name = "a").type("почти"); store.clear(); runCurrent(); assertThat(entry(8).text).isEqualTo("почти"); open(name = "b").run { withEntry {} }; runCurrent(); assertThat(notes.all.value).hasSize(3); store.clear(); runCurrent(); assertThat(notes.all.value).hasSize(2) }
    @Test fun `a new entry is found again after the system closed the app`() = test { open(name = "same").type("първо"); advanceTimeBy(1_000); val again = open(name = "same"); runCurrent(); assertThat(again.text).isEqualTo("първо"); again.type("първо и второ"); advanceTimeBy(1_000); assertThat(notes.all.value).hasSize(2); assertThat(entry(8).text).isEqualTo("първо и второ") }

    @Test fun `an old entry opens as it is and only reading changes nothing`() = test {
        val before = entry(7); val m = open(EditorKey(7)); assertThat(m.text).isEqualTo("# Ден\nс #Sport"); m.now.run { assertThat(day).isEqualTo(LocalDate(2026, 12, 13)); assertThat(tags).containsExactly("#walk", "@Ana", "#sport").inOrder(); assertThat(inText).containsExactly("#sport"); assertThat(backdrop).isEqualTo(Backdrop.of("color:sage")); assertThat(font).isEqualTo(EntryFont.Handwritten); assertThat(question).isNull(); assertThat(fresh).isFalse() }
        m.type(m.text); store.clear(); runCurrent(); assertThat(entry(7)).isEqualTo(before)
    }
    @Test fun `a version brought back elsewhere is on the page, but never over newer words`() = test { val m = open(EditorKey(7)); notes.all.value = notes.all.value.map { it.copy(text = "старо #x") }; runCurrent(); assertThat(m.text).isEqualTo("старо #x"); assertThat(m.now.inText).containsExactly("#x"); m.type("ново"); notes.all.value = notes.all.value.map { it.copy(text = "чуждо") }; runCurrent(); assertThat(m.text).isEqualTo("ново"); advanceTimeBy(1_000); assertThat(entry(7).text).isEqualTo("ново") }
    @Test fun `what was tracked stays with the entry`() = test { trackers.stop("sleep"); val m = open(EditorKey(7)); assertThat(m.now.run { tracker?.id to level }).isEqualTo("sleep" to 4); m.type("друго"); advanceTimeBy(1_000); assertThat(entry(7).track).isEqualTo(Track("sleep", 4)); m.feel(2); advanceTimeBy(1_000); assertThat(entry(7).track).isEqualTo(Track("sleep", 2)); m.feel(2); advanceTimeBy(1_000); assertThat(entry(7).track).isNull() }
    @Test fun `a face alone is an entry and is asked about the feeling first`() = test { val m = open(); assertThat(m.now.run { listOf(tracker?.id, level, nothing) }).isEqualTo(listOf("feeling", null, true)); m.feel(5); assertThat(m.now.nothing).isFalse(); advanceTimeBy(1_000); assertThat(entry(8).run { text to track }).isEqualTo("" to Track("feeling", 5)); store.clear(); runCurrent(); assertThat(notes.all.value).hasSize(2) }
    @Test fun `without the feeling it asks about the first thing, and about nothing when there is nothing`() = test { trackers.stop("feeling"); val m = open(); assertThat(m.now.tracker?.id).isEqualTo("sleep"); trackers.stop("sleep"); trackers.stop("food"); runCurrent(); assertThat(m.now.tracker).isNull(); m.feel(3); assertThat(m.now.nothing).isTrue() }
    @Test fun `a tag that leaves the text leaves the entry and the chosen ones stay`() = test { val m = open(EditorKey(7)); m.type("без"); advanceTimeBy(1_000); assertThat(entry(7).tags).containsExactly("#walk", "@Ana"); assertThat(m.now.inText).isEmpty() }
    @Test fun `tags are typed, chosen and known by one spelling`() = test { val m = open(EditorKey(7)); assertThat(m.add("12")).isFalse(); assertThat(m.add("дълга разходка")).isTrue(); m.add("@ana"); m.add("sport"); m.toggle("#walk"); runCurrent(); assertThat(m.now.tags).containsExactly("@Ana", "#дълга-разходка", "#sport").inOrder() }
    @Test fun `an entry begun from a tag or for a past day`() = test { val m = open(EditorKey(day = LocalDate(2026, 12, 1), tag = "#sport")); assertThat(m.now.run { day to tags }).isEqualTo(LocalDate(2026, 12, 1) to listOf("#sport")); assertThat(m.now.question).isNull(); m.type("x"); advanceTimeBy(1_000); assertThat(entry(8).day).isEqualTo(LocalDate(2026, 12, 1)) }
    @Test fun `it moves to another day but never to one that has not come`() = test { val m = open(EditorKey(7)); m.moveTo(LocalDate(2026, 12, 15)); advanceTimeBy(1_000); assertThat(entry(7).day).isEqualTo(LocalDate(2026, 12, 13)); m.moveTo(LocalDate(2026, 12, 5)); assertThat(m.now.day).isEqualTo(LocalDate(2026, 12, 5)); advanceTimeBy(1_000); assertThat(entry(7).day).isEqualTo(LocalDate(2026, 12, 5)) }
    @Test fun `an empty page left open over midnight is for the new day`() = test { val m = open(); clock.set(LocalDateTime(2026, 12, 15, 0, 5)); advanceTimeBy(61_000); assertThat(m.now.day).isEqualTo(LocalDate(2026, 12, 15)) }

    @Test fun `a new entry has the usual letters and the size the person reads at`() = test { letters.useForNewEntries("literata"); letters.setSize(20); val m = open(); assertThat(m.now.run { font to size }).isEqualTo(EntryFont.Bookish to 20); m.type("x"); advanceTimeBy(1_000); assertThat(entry(8).font).isEqualTo("literata") }
    @Test fun `the background is chosen before the first word and seen at once`() = test { val m = open(); var id = 0L; m.withEntry { id = it }; runCurrent(); notes.setBackground(id, "color:mint"); runCurrent(); assertThat(m.now.backdrop?.id).isEqualTo("color:mint"); m.type("x"); advanceTimeBy(1_000); assertThat(entry(id).run { text to background }).isEqualTo("x" to "color:mint") }

    @Test fun `the question is for an empty page of today, changes and can be turned off`() = test {
        val m = open(); val first = m.now.question!!; m.anotherQuestion(); assertThat(m.now.question).isEqualTo(first.copy(another = 1)); m.type("x"); assertThat(m.now.question).isNull(); m.type(""); assertThat(m.now.question).isNotNull(); questions.set(false); runCurrent(); assertThat(m.now.question).isNull(); assertThat(questions.on.first()).isFalse()
val diary = listOf("а", "б", "в"); fun of(day: LocalDate, another: Int = 0, own: List<String> = emptyList()) = Asked(day, another, own).of(diary)
        assertThat(of(today)).isNotEqualTo(of(LocalDate(2026, 12, 15))); assertThat((0..2).map { of(today, it) }).containsExactlyElementsIn(diary); assertThat(diary).contains(of(LocalDate(1950, 1, 1)))
        // Their own come first, one for each day, and then those of the diary.
        assertThat(of(today, own = listOf("мой"))).isEqualTo("мой"); assertThat((0..3).map { of(today, it, listOf("мой")) }).containsExactly("мой", "а", "б", "в").inOrder()
    }

    @Test fun `the first photo is free, the second asks for plus, and those that are there stay`() = test {
        val m = open(); val went = ArrayList<String>(); fun add() { m.addPhoto({ went += "choose $it" }, { went += "plus" }); runCurrent() }
        add(); m.type("ден\n\n![](photo:1)\n\n"); add(); plus.active.value = true; add(); plus.active.value = false; assertThat(went).containsExactly("choose n1", "plus", "choose n1").inOrder(); advanceTimeBy(1_000); assertThat(entry(8).text).contains("photo:1")
        photos.hand("n1", "p9"); assertThat(m.chosen.first()).isEqualTo("p9"); photos.paths = mapOf("p9" to "/x"); assertThat(m.photo("p9")).isEqualTo("/x"); assertThat(m.photo("p8")).isNull()
    }
    @Test fun `a full phone is told of, nothing is left behind and it is tried again`() = test {
        val m = open(); notes.full = true; m.type("важно"); advanceTimeBy(1_000); assertThat(m.now.stuck).isTrue(); var left = 0; m.finish { left++ }; runCurrent(); assertThat(left).isEqualTo(0)
        notes.full = false; advanceTimeBy(6_000); assertThat(entry(8).text).isEqualTo("важно"); assertThat(m.now.stuck).isFalse(); m.finish { left++ }; m.finish { left++ }; runCurrent(); assertThat(left).isEqualTo(1)
    }
    @Test fun `deleted with its last words and brought back`() = test {
        val m = open(EditorKey(7)); m.type("последно"); var undo = {}; m.delete { undo = it }; runCurrent(); assertThat(notes.all.value).isEmpty(); store.clear(); runCurrent(); assertThat(trash.deleted.value.single().note.text).isEqualTo("последно"); undo(); runCurrent(); assertThat(entry(7).text).isEqualTo("последно")
    }
    @Test fun `kept in sight and let go`() = test { val m = open(EditorKey(7)); val said = ArrayList<Boolean>(); m.pin { said += it }; runCurrent(); assertThat(m.now.pinned).isTrue(); m.pin { said += it }; runCurrent(); assertThat(m.now.pinned).isFalse(); assertThat(said).containsExactly(true); for (i in 1..3) notes.save(com.nmp90.mysimplediary.notes.api.domain.NoteDraft(text = "$i"))!!.let { notes.pin(it) }; m.pin { said += it }; runCurrent(); assertThat(said).containsExactly(true, false) }
    @Test fun `an entry that is not there any more says so`() = test { val m = open(EditorKey(99)); runCurrent(); assertThat(m.missing.value).isTrue(); assertThat(m.state.value).isNull(); m.type("x"); m.flush(); runCurrent(); assertThat(notes.all.value).hasSize(1) }
    @Test fun `templates and questions of the person are there`() = test { questions.setQuestions(listOf("мой?")); questions.setTemplates(listOf("# т")); val m = open(); assertThat(m.now.question!!.own).containsExactly("мой?"); assertThat(m.now.templates).containsExactly("# т"); assertThat(m.now.plus).isFalse(); plus.active.value = true; runCurrent(); assertThat(m.now.plus).isTrue() }
    @Test fun `own starters are added, changed and removed`() = test {
        val s = StartersViewModel(questions, plus); s.question(null, " Как спа?\nДобре ли? "); s.question(null, "  "); s.question(null, "б"); s.question(0, "а"); runCurrent(); assertThat(questions.questions.first()).containsExactly("а", "б").inOrder(); s.question(0, ""); s.question(7, ""); s.template(null, "\n# Т\n- [ ] \n"); s.set(false); runCurrent()
        assertThat(questions.questions.first()).containsExactly("б"); assertThat(questions.templates.first()).containsExactly("# Т\n- [ ] "); assertThat(questions.on.first()).isFalse()
    }
}
