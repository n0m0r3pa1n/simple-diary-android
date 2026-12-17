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
