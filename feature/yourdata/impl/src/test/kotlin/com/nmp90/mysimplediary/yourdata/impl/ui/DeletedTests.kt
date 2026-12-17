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
        val m = YourDataViewModel(com.nmp90.mysimplediary.notes.api.FakeWholeDiary(notes), FakeTrash(notes), object : com.nmp90.mysimplediary.yourdata.impl.domain.Exporter { override suspend fun export(address: String, format: com.nmp90.mysimplediary.yourdata.impl.domain.Format, progress: (Float) -> Unit): com.nmp90.mysimplediary.base.Outcome<Unit> { asked += "$address $format"; progress(.5f); return said } })
        suspend fun now() = m.state.first { it != null }!!
        assertThat(now()).isEqualTo(YourDataState(1, 0)); m.export("a", com.nmp90.mysimplediary.yourdata.impl.domain.Format.Json); assertThat(now().export).isEqualTo(ExportState.Done); said = com.nmp90.mysimplediary.base.Outcome.Failed(com.nmp90.mysimplediary.base.Outcome.Reason.NoSpace); m.export("b", com.nmp90.mysimplediary.yourdata.impl.domain.Format.Markdown); assertThat(now().export).isEqualTo(ExportState.Failed(com.nmp90.mysimplediary.base.Outcome.Reason.NoSpace)); assertThat(asked).containsExactly("a Json", "b Markdown").inOrder()
    }
}
