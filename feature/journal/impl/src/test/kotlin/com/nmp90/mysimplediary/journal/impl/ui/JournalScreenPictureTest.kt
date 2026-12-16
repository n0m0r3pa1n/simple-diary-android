package com.nmp90.mysimplediary.journal.impl.ui

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.core.app.ApplicationProvider
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.journal.impl.domain.DayPart
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.PinnedNote
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.BackdropPictures
import com.nmp90.mysimplediary.richtext.EntryBrief
import com.nmp90.mysimplediary.richtext.Shown
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

internal val today = LocalDate(2026, 12, 14)
private fun face(name: String, character: String, level: Int) = Shown(Words.Plain(name), character, 0, level)
private fun entry(id: Long, text: String, h: Int, m: Int, shown: Shown? = null, tags: List<String> = emptyList(), day: LocalDate = today, background: String? = null, font: String? = null) = EntryBrief.of(id, day, LocalTime(h, m), text, shown, tags, background, font) { null }
private val trackers = listOf("Feeling" to "cat", "Sleep" to "sleepy-dog", "Food" to "bowl").map { (n, c) -> Tracker(n.lowercase(), Words.Plain(n), Words.Plain(n), c) }
private val full = JournalState(today, DayPart.Evening, trackers = trackers, soFar = listOf(entry(1, "# Walked home\nTook the long way through the **park** and didn't look at my phone once.", 18, 40, tags = listOf("#sport")), entry(2, "Lentil soup with Ana. No coffee after lunch, let's see if it helps.", 13, 15, face("Food", "bowl", 4)), entry(3, "Woke up at three and at five.", 7, 50, face("Sleep", "sleepy-dog", 2))),
    faces = mapOf(LocalDate(2026, 12, 13) to listOf(face("Feeling", "cat", 5), face("Sleep", "sleepy-dog", 4))))
private val past = listOf(JournalItem.Day(LocalDate(2026, 12, 13)), JournalItem.Entry(entry(4, "# Calm Sunday\nSlept in and went for a long walk in the park.", 21, 10, day = LocalDate(2026, 12, 13), background = "scene:animal-fox")), JournalItem.Day(LocalDate(2026, 12, 12)), JournalItem.Entry(entry(5, "# Market and soup\nBought winter vegetables.\n- [x] лук\n- [ ] моркови", 12, 0, day = LocalDate(2026, 12, 12), background = "color:dusk", font = "literata")), JournalItem.Day(LocalDate(2026, 11, 28)), JournalItem.Entry(entry(6, "Просто дума.", 9, 5, face("Feeling", "cat", 3), day = LocalDate(2026, 11, 28))))

class JournalScreenPictureTest : PictureTest() {
    @Before fun load() { BackdropPictures.load(ApplicationProvider.getApplicationContext(), Backdrop.of("scene:animal-fox") as Backdrop.Picture, true) }
    private var shown = -1
    private fun shot(name: String, state: JournalState, items: List<JournalItem> = emptyList(), from: Int = 0, views: List<com.nmp90.mysimplediary.uitesting.View> = Views) { val done = LoadState.NotLoading(true); val pages = MutableStateFlow(PagingData.from(items, LoadStates(done, done, done))); picture(name, views, ready = { (shown == items.size).also { if (it) shown = -1 } }) { val list = rememberLazyListState(); val all = remember { pages }.collectAsLazyPagingItems(); val n = all.itemCount; SideEffect { shown = n }; JournalScreen(state, all, JournalWays(), list); LaunchedEffect(all.itemCount) { if (all.itemCount > 0) { withFrameNanos {}; list.scrollToItem(from) } } } }

    @Test fun today() = shot("journal", full, past)
    @Test fun `the first day`() = shot("journal-first", JournalState(today, DayPart.Morning, trackers = trackers, first = true))
    @Test fun `a goal in sight`() = shot("journal-goal", full.copy(pinned = listOf(PinnedNote(Note(9, today, null, "", changed = Instant.fromEpochMilliseconds(0)), "Run 5 km without stopping", 3, 5, "4 km on Saturday"))), views = Views.take(3))
    @Test fun `earlier days`() = shot("journal-past", full, past, 2, Views.take(4))
}
