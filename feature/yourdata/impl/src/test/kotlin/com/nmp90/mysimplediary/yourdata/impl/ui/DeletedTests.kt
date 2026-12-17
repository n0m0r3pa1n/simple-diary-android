package com.nmp90.mysimplediary.yourdata.impl.ui

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeTrash
import com.nmp90.mysimplediary.notes.api.domain.DeletedNote
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

internal fun deleted(id: Long, text: String, left: Int) = DeletedNote(Note(id, LocalDate(2026, 12, 1), null, text, changed = Instant.fromEpochMilliseconds(0)), left)

class DeletedScreenPictureTest : PictureTest() {
    @Test fun deleted() = picture("deleted") { DeletedScreen(listOf(deleted(1, "# Grocery list\n- milk\n- bread\n- candles", 28), deleted(2, "Started and never finished this one.", 1)), {}, {}, {}) }
    @Test fun nothing() = picture("deleted-none", Views.take(1)) { DeletedScreen(emptyList(), {}, {}, {}) }
}

class DeletedViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    @Test fun `an entry comes back or goes for good`() = runBlocking<Unit> { val notes = FakeNotes(); val trash = FakeTrash(notes); val a = notes.save(NoteDraft(text = "а"))!!; val b = notes.save(NoteDraft(text = "б"))!!; trash.delete(a); trash.delete(b); DeletedViewModel(trash).run { restore(a); erase(b) }; assertThat(notes.all.value.map { it.text }).containsExactly("а"); assertThat(trash.deleted.value).isEmpty() }
}

class YourDataScreenPictureTest : PictureTest() {
    @Test fun data() = picture("data") { YourDataScreen(YourDataState(214, 2), com.nmp90.mysimplediary.yourdata.impl.domain.Format.Markdown, {}, {}, {}, {}) }
    @Test fun `while it is written`() = picture("data-writing", Views.take(1)) { YourDataScreen(YourDataState(214, 0, ExportState.Writing(.4f)), com.nmp90.mysimplediary.yourdata.impl.domain.Format.Json, {}, {}, {}, {}) }
}

class YourDataViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    @Test fun `it counts, writes once at a time and says how it went`() = runBlocking<Unit> {
        val notes = FakeNotes(); notes.save(NoteDraft(text = "а")); var said: com.nmp90.mysimplediary.base.Outcome<Unit> = com.nmp90.mysimplediary.base.Outcome.Done(Unit); val asked = ArrayList<String>()
        val m = YourDataViewModel(com.nmp90.mysimplediary.notes.api.FakeWholeDiary(notes), FakeTrash(notes), object : com.nmp90.mysimplediary.yourdata.impl.domain.Exporter { override suspend fun export(address: String, format: com.nmp90.mysimplediary.yourdata.impl.domain.Format, progress: (Float) -> Unit): com.nmp90.mysimplediary.base.Outcome<Unit> { asked += "$address $format"; progress(.5f); return said } }, com.nmp90.mysimplediary.plus.api.FakePlus())
        suspend fun now() = m.state.first { it != null }!!
        assertThat(now()).isEqualTo(YourDataState(1, 0)); m.export("a", com.nmp90.mysimplediary.yourdata.impl.domain.Format.Json); assertThat(now().export).isEqualTo(ExportState.Done); said = com.nmp90.mysimplediary.base.Outcome.Failed(com.nmp90.mysimplediary.base.Outcome.Reason.NoSpace); m.export("b", com.nmp90.mysimplediary.yourdata.impl.domain.Format.Markdown); assertThat(now().export).isEqualTo(ExportState.Failed(com.nmp90.mysimplediary.base.Outcome.Reason.NoSpace)); assertThat(asked).containsExactly("a Json", "b Markdown").inOrder()
    }
}

class BookScreenPictureTest : PictureTest() {
    private val state = BookState(listOf(Which(2026, photos = 23)), Which(2026, photos = 23), pages = 168)
    @Test fun book() = picture("book") { BookScreen(state, BookWays()) }
    @Test fun making() = picture("book-making", Views.take(1)) { BookScreen(state.copy(export = ExportState.Writing(.4f)), BookWays()) }
}
class BookDaysSheetPictureTest : PictureTest() { @Test fun days() = picture("book-days", Views.take(1)) { BookDaysSheet(BookState(listOf(Which(2026), Which(2025), Which(), Which(month = kotlinx.datetime.LocalDate(2026, 12, 1))), Which(2026))) {} } }

class BookViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val asked = ArrayList<com.nmp90.mysimplediary.yourdata.impl.domain.BookPlan>(); private var said: com.nmp90.mysimplediary.base.Outcome<Unit> = com.nmp90.mysimplediary.base.Outcome.Done(Unit)
    private val binder = object : com.nmp90.mysimplediary.yourdata.impl.domain.Bookbinder { override suspend fun pages(plan: com.nmp90.mysimplediary.yourdata.impl.domain.BookPlan): Int { asked += plan; return 12 }; override suspend fun bind(plan: com.nmp90.mysimplediary.yourdata.impl.domain.BookPlan, address: String, progress: (Float) -> Unit): com.nmp90.mysimplediary.base.Outcome<Unit> { asked += plan; progress(.5f); return said } }
    private fun model(vararg days: String) = runBlocking { val notes = FakeNotes(); for (d in days) notes.save(NoteDraft(day = kotlinx.datetime.LocalDate.parse(d), text = "а\n![](photo:1)")); val now = kotlinx.coroutines.Dispatchers.Unconfined; BookViewModel(com.nmp90.mysimplediary.notes.api.FakeWholeDiary(notes), binder, com.nmp90.mysimplediary.appearance.api.FakeHouse(), com.nmp90.mysimplediary.base.FakeClock(), com.nmp90.mysimplediary.base.DiaryDispatchers(now, now)) }
    private fun BookViewModel.now() = runBlocking { state.first { it?.pages != null || it?.choices?.isEmpty() == true }!! }
    @Test fun `the newest year is offered first, then everything and the months`() { val m = model("2025-03-04", "2026-01-02", "2026-01-09", "2026-12-01"); m.now().run { assertThat(chosen).isEqualTo(Which(2026, photos = 3)); assertThat(choices.map { it.year ?: it.month?.toString() }).containsExactly(2026, 2025, null, "2026-12-01", "2026-01-01", "2025-03-01").inOrder(); assertThat(pages).isEqualTo(12) }; asked.last().run { assertThat("$from $to").isEqualTo("2026-01-01 2026-12-31") } }
    @Test fun `a month, everything, and what is left out`() { val m = model("2025-03-04", "2026-02-09"); m.now(); m.choose(Which(month = kotlinx.datetime.LocalDate(2026, 2, 1), photos = 1)); m.photos(false); m.tracked(false); m.now(); asked.last().run { assertThat("$from $to $photos $tracked").isEqualTo("2026-02-01 2026-02-28 false false") }; m.choose(Which(photos = 2)); m.now(); asked.last().run { assertThat("$from $to").isEqualTo("2025-03-04 2026-02-09") } }
    @Test fun `it says how it went`() { val m = model("2026-02-09"); m.now(); m.save("a", "2026"); assertThat(m.now().export).isEqualTo(ExportState.Done); assertThat(asked.last().title).isEqualTo("2026"); said = com.nmp90.mysimplediary.base.Outcome.Failed(com.nmp90.mysimplediary.base.Outcome.Reason.NoSpace); m.save("b", "x"); assertThat(m.now().export).isEqualTo(ExportState.Failed(com.nmp90.mysimplediary.base.Outcome.Reason.NoSpace)); m.photos(false); assertThat(m.now().export).isEqualTo(ExportState.Waiting) }
    @Test fun `an empty diary makes no book`() { val m = model(); m.now().run { assertThat(choices).isEmpty(); assertThat(pages).isNull() } }
}

class PrivacyScreenPictureTest : PictureTest() { @Test fun privacy() = picture("privacy") { PrivacyScreen {} } }
