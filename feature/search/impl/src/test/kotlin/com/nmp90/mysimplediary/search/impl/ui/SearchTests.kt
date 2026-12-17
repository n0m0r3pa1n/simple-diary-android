package com.nmp90.mysimplediary.search.impl.ui

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStore
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.api.FakeMeaning
import com.nmp90.mysimplediary.ai.api.domain.Near
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeSearch
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.search.api.ui.TagKey
import com.nmp90.mysimplediary.search.impl.data.StoredRecent
import com.nmp90.mysimplediary.search.impl.domain.Since
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test

private val today = LocalDate(2026, 12, 14)

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    private val clock = FakeClock(); private val notes = FakeNotes(clock = clock); private val trackers = FakeTrackers(); private val search = FakeSearch(notes); private val recent = StoredRecent(InMemoryPreferences()); private val store = ViewModelStore(); private val meaning = FakeMeaning(on = false)
    private fun test(body: suspend TestScope.() -> Unit) = runTest(main.dispatcher) { try { body() } finally { store.clear(); runCurrent() } }
    private suspend fun write(text: String, d: LocalDate = today, track: Track? = null, tags: List<String> = emptyList()) = notes.save(NoteDraft(day = d, text = text, track = track, tags = tags))!!
    private fun TestScope.model() = SearchViewModel(search, notes, trackers, meaning, recent, clock).also { store.put("s", it); it.state.launchIn(backgroundScope); runCurrent() }

    @Test fun `words are looked for after a moment, not letter by letter`() = test { write("разходка в парка"); val m = model(); assertThat(m.state.value.hits).isNull(); for (w in listOf("п", "па", "пар")) m.change { it.copy(words = w) }; advanceTimeBy(500); assertThat(m.state.value.hits!!.single().marks).containsExactly(11..13); assertThat(search.asked.map { it.words }).containsExactly("пар") }
    @Test fun `every filter narrows and all of them go into one question`() = test {
        write("а", track = Track("feeling", 5), tags = listOf("#walk")); write("б", track = Track("feeling", 5)); val m = model(); m.change { Wanted(level = 5) }; runCurrent(); assertThat(m.state.value.hits).hasSize(2); m.change { it.copy(tags = setOf("#walk"), since = Since.Week, photos = false) }; runCurrent(); assertThat(m.state.value.hits!!.single().snippet).isEqualTo("а")
        assertThat(search.asked.last()).isEqualTo(SearchQuery(tags = setOf("#walk"), tracker = "feeling", levels = setOf(5), from = LocalDate(2026, 12, 8))); m.change { Wanted() }; runCurrent(); assertThat(m.state.value.hits).isNull()
    }
    @Test fun `what means the same stands under what says the words`() = test {
        val said = write("притесних се"); val meant = write("# Късно\nпак гледах **телефона** в леглото", tags = listOf("#work")); val gone = write("изтрито"); notes.all.value = notes.all.value.filter { it.id != gone }; meaning.close = listOf(Near(gone, .95), Near(said, .9), Near(meant, .8)); val m = model()
        m.change { it.copy(words = "притесних") }; advanceTimeBy(1_000); assertThat(m.state.value.near).isEmpty(); assertThat(meaning.asked).isEmpty()
        meaning.ready.value = true; m.change { it.copy(words = "пр") }; advanceTimeBy(1_000); assertThat(meaning.asked).isEmpty(); m.change { it.copy(words = "притесни") }; advanceTimeBy(200); m.change { it.copy(words = "притесних") }; advanceTimeBy(1_000); assertThat(meaning.asked).containsExactly("притесних")
        m.state.value.run { assertThat(hits!!.map { it.id }).containsExactly(said); assertThat(near.map { listOf(it.id, it.title, it.snippet) }).containsExactly(listOf(meant, "Късно", "пак гледах телефона в леглото")) }
        // While the search is open another entry was read, or one was deleted.
        val late = write("не спах"); meaning.close += Near(late, .78); meaning.caughtUp.value++; runCurrent(); assertThat(m.state.value.near.map { it.id }).containsExactly(meant); advanceTimeBy(1_000); assertThat(m.state.value.near.map { it.id }).containsExactly(meant, late).inOrder()
        m.change { it.copy(tags = setOf("#other")) }; advanceTimeBy(1_000); assertThat(m.state.value.near).isEmpty(); m.change { Wanted() }; runCurrent(); assertThat(m.state.value.near).isEmpty()
    }
    @Test fun `without the feeling the faces are about the first thing`() = test { trackers.stop("feeling"); assertThat(model().state.value.asked?.id).isEqualTo("sleep") }
    @Test fun `words are remembered once they led somewhere`() = test { val m = model(); m.change { it.copy(words = " Парк ") }; assertThat(recent.words.first()).isEmpty(); m.remember(); for (w in listOf("а", "б", "в", "г", "парк", "д")) recent.add(w); runCurrent(); assertThat(m.state.value.recent).containsExactly("д", "парк", "г", "в", "б").inOrder(); recent.add("  "); m.forget(); runCurrent(); assertThat(m.state.value.recent).isEmpty() }
    @Test fun `how far back`() { assertThat(Since.entries.map { it.from(today) }).containsExactly(null, LocalDate(2026, 12, 8), LocalDate(2026, 11, 15), LocalDate(2025, 12, 15)).inOrder() }
    @Test fun `a tag has its size and its days`() = test {
        write("а", tags = listOf("#sport", "@Ana")); write("б", LocalDate(2026, 11, 3), tags = listOf("#sport")); val m = TagViewModel(TagKey("#sport"), notes, trackers, FakePhotos(), clock).also { store.put("t", it); it.state.launchIn(backgroundScope); runCurrent() }; assertThat(m.state.value).isEqualTo(TagState("#sport", today, 2, 1))
        val all = flowOf(m.byDay(PagingData.from(notes.all.value), emptyList())).asSnapshot(); assertThat(all.map { if (it is TagItem.Day) "${it.day}" else (it as TagItem.Entry).entry.run { "$body $tags" } }).containsExactly("2026-12-14", "а [@Ana]", "2026-11-03", "б []").inOrder()
    }
}

private val cat = Tracker("feeling", Words.Plain("Feeling"), Words.Plain(""), "cat")
class SearchScreenPictureTest : PictureTest() {
    private val start = SearchState(Wanted(), listOf("walk", "worried about work"), listOf("#walk", "#family", "#work", "#sport", "#friends", "@Ana", "@Peter"), cat)
    private val hits = listOf(Hit(1, LocalDate(2026, 12, 13), "Calm Sunday", emptyList(), "Slept in and went for a long walk in the park. The air was cold and clear…", listOf(29..32), Shown(cat.name, "cat", 0, 5)), Hit(2, LocalDate(2025, 11, 21), "First walk", listOf(6..9), "Short walk before work, everything white and silent.", listOf(6..9), null))
    @Test fun start() = picture("search-start") { SearchScreen(start, today, SearchWays()) }
    @Test fun found() = picture("search") { SearchScreen(start.copy(wanted = Wanted("walk", tags = setOf("#walk")), hits = hits), today, SearchWays()) }
    @Test fun near() = picture("search-near", Views.take(1)) { SearchScreen(start.copy(wanted = Wanted("long walk"), hits = hits.take(1), near = hits.drop(1)), today, SearchWays()) }
    @Test fun meant() = picture("search-meaning") { SearchScreen(start.copy(wanted = Wanted("worried about work"), hits = emptyList(), near = listOf(Hit(3, LocalDate(2026, 12, 7), "Late again", emptyList(), "The release slipped and I kept checking my phone in bed.", emptyList(), null), Hit(4, LocalDate(2026, 11, 19), "Couldn't sleep", emptyList(), "What if they don't extend the contract?", emptyList(), Shown(cat.name, "cat", 0, 1)))), today, SearchWays()) }
    @Test fun `nothing found`() = picture("search-nothing", Views.take(1)) { SearchScreen(start.copy(wanted = Wanted("dragon", level = 5), hits = emptyList()), today, SearchWays()) }
}
class TagScreenPictureTest : PictureTest() {
    private val items = listOf(TagItem.Day(today), TagItem.Entry(EntryBrief.of(1, today, null, "# Three kilometres in the park\nCold air, easy pace. The last hill was still hard.", Shown(cat.name, "cat", 0, 4), emptyList(), null, null) { null }), TagItem.Day(LocalDate(2026, 11, 28)), TagItem.Entry(EntryBrief.of(2, LocalDate(2026, 11, 28), null, "Too cold for the park", null, listOf("@Ana"), null, null) { null }))
    private val done = LoadState.NotLoading(true)
    private var shown = 0
    @Test fun tag() = picture("tag", ready = { (shown == items.size).also { if (it) shown = 0 } }) { val pages = remember { MutableStateFlow(PagingData.from(items, LoadStates(done, done, done))) }.collectAsLazyPagingItems(); val n = pages.itemCount; SideEffect { shown = n }; TagScreen(TagState("#sport", today, 9, 3), pages, {}, {}, {}, {}) }
}
