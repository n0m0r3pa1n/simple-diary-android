package com.nmp90.mysimplediary.appearance.impl.ui

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.appearance.api.FakeLetters
import com.nmp90.mysimplediary.appearance.impl.data.StoredHouse
import com.nmp90.mysimplediary.appearance.impl.data.StoredLetters
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class ChoosingViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    private val plus = FakePlus(); private val letters = FakeLetters(); private val notes = FakeNotes()
    private suspend fun note(text: String = "# Calm **Sunday**\nA *long* walk") = notes.save(NoteDraft(text = text))!!

    @Test fun `only the hills and the place where the house is are open`() { val s = PlaceState(Place.Sea, false); assertThat(Place.entries.filterNot(s::locked)).containsExactly(Place.Hills, Place.Sea); assertThat(Place.entries.filter(PlaceState(Place.Hills, true)::locked)).isEmpty() }
    @Test fun `the house moves and an unknown place is the hills`() = runTest { val house = FakeHouse("moon"); PlaceViewModel(house, plus).run { state.test { assertThat(expectMostRecentItem()).isEqualTo(PlaceState(Place.Hills, false)); move(Place.Lake); assertThat(awaitItem()!!.home).isEqualTo(Place.Lake); plus.active.value = true; assertThat(awaitItem()!!.plus).isTrue() } } }

    @Test fun `an entry is tried on as it is`() = runTest { val id = note(); notes.setBackground(id, "scene:animal-fox"); notes.setFont(id, "caveat"); EntryLookViewModel(id, notes, letters, plus).state.test { expectMostRecentItem()!!.run { assertThat(this.sample).isEqualTo(Sample(notes.note(id).first()!!.day, "Calm Sunday", "A long walk")); assertThat(backdrop?.id).isEqualTo("scene:animal-fox"); assertThat(font).isEqualTo(EntryFont.Handwritten) } } }
    @Test fun `names this version does not know are shown as usual and kept`() = runTest { val id = note(); notes.setBackground(id, "scene:dragon"); notes.setFont(id, "papyrus"); EntryLookViewModel(id, notes, letters, plus).state.test { expectMostRecentItem()!!.run { assertThat(backdrop).isNull(); assertThat(font).isEqualTo(EntryFont.Friendly) } }; assertThat(notes.note(id).first()!!.run { background to font }).isEqualTo("scene:dragon" to "papyrus") }
    @Test fun `what was chosen with plus stays when plus ends`() { val whale = Backdrop.of("scene:animal-whale"); val s = EntryLook(Sample(), whale, EntryFont.Elegant, 17, false); assertThat(s.locked(whale)).isFalse(); assertThat(s.locked(EntryFont.Elegant)).isFalse(); assertThat(s.locked(Backdrop.of("scene:animal-owl"))).isTrue(); assertThat(s.locked(EntryFont.Round)).isTrue(); assertThat(s.locked(null as Backdrop?)).isFalse(); assertThat(s.copy(plus = true).locked(EntryFont.Round)).isFalse() }

    @Test fun `a backdrop belongs to one entry and can be taken off`() = runTest { val a = note(); val b = note("other"); EntryLookViewModel(a, notes, letters, plus).run { backdrop(Backdrop.of("color:sage")); assertThat(notes.note(a).first()!!.background).isEqualTo("color:sage"); assertThat(notes.note(b).first()!!.background).isNull(); backdrop(null); assertThat(notes.note(a).first()!!.background).isNull() } }
    @Test fun `a font is for this entry, for all to come, or for both`() = runTest {
        val id = note(); EntryLookViewModel(id, notes, letters, plus).font(EntryFont.Bookish, 19, false); assertThat(notes.note(id).first()!!.font).isEqualTo("literata"); assertThat(letters.forNewEntries.value).isNull(); assertThat(letters.size.value).isEqualTo(19)
        EntryLookViewModel(id, notes, letters, plus).font(EntryFont.Handwritten, 19, true); assertThat(letters.forNewEntries.value).isEqualTo("caveat")
        EntryLookViewModel(null, notes, letters, plus).run { font(EntryFont.Friendly, 15, false); assertThat(letters.forNewEntries.value).isEqualTo("nunito"); assertThat(notes.note(id).first()!!.font).isEqualTo("caveat"); state.test { assertThat(expectMostRecentItem()!!.run { listOf(sample, font, size) }).isEqualTo(listOf(Sample(), EntryFont.Friendly, 15)) } }
    }
    @Test fun `the house and the letters survive a restart`() = runTest {
        val p = InMemoryPreferences(); assertThat(StoredHouse(p).place.first()).isEqualTo("hills"); StoredHouse(p).move("sea"); assertThat(StoredHouse(p).place.first()).isEqualTo("sea")
        StoredLetters(p).run { assertThat(forNewEntries.first()).isNull(); assertThat(size.first()).isEqualTo(17); useForNewEntries("caveat"); setSize(20) }; StoredLetters(p).run { assertThat(forNewEntries.first()).isEqualTo("caveat"); assertThat(size.first()).isEqualTo(20); useForNewEntries(null); assertThat(forNewEntries.first()).isNull() }
    }
}
