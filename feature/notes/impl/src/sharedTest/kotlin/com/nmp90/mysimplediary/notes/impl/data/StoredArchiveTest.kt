package com.nmp90.mysimplediary.notes.impl.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.notes.api.domain.ArchivedNote
import com.nmp90.mysimplediary.notes.api.domain.ArchivedVersion
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.notes.api.domain.Track
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.days

@RunWith(AndroidJUnit4::class)
class StoredArchiveTest {
    @get:Rule val diary = DiaryRule()
    private val archive by lazy { StoredArchive(diary.db, diary.clock) }
    private val now get() = diary.clock.now().toEpochMilliseconds()
    private fun note(uuid: String, text: String, at: Long = now) = ArchivedNote(uuid, text, at, "2026-12-13", 600, at, at)
    private suspend fun all() = archive.read().associateBy { it.uuid }
    private suspend fun empty() { for (n in diary.db.notes().allOfThem()) { diary.trash.delete(n.note.id!!); diary.trash.erase(n.note.id!!) } }

    @Test fun everythingComesBackAsItWas() = runBlocking<Unit> {
        val id = diary.notes.save(NoteDraft(day = LocalDate(2026, 12, 1), text = "ден с #sport", tags = listOf("#walk", "@Ана"), track = Track("feeling", 4), font = "caveat"))!!; diary.notes.setBackground(id, "color:sage"); diary.notes.pin(id); diary.trash.delete(diary.notes.save(NoteDraft(text = "изтрит"))!!); diary.notes.save(NoteDraft(text = "", track = Track("sleep", 2)))
        diary.db.notes().keep(com.nmp90.mysimplediary.database.VersionRow(noteId = id, text = "по-рано", savedAt = 5)); val before = archive.read(); assertThat(before).hasSize(3); empty(); assertThat(archive.read()).isEmpty()
        assertThat(archive.merge(before)).isEqualTo(3); assertThat(archive.read().toSet()).isEqualTo(before.toSet()); val search = StoredSearch(diary.db); assertThat(search.search(SearchQuery("ден")).first()).hasSize(1); assertThat(search.search(SearchQuery(tags = setOf("@Ана"))).first()).hasSize(1); assertThat(diary.trash.deleted.first()).hasSize(1)
        // A second time adds nothing.
        assertThat(archive.merge(before)).isEqualTo(0); assertThat(archive.read().toSet()).isEqualTo(before.toSet())
    }
    @Test fun theNewerWinsAndTheOtherWordsStayAsAVersion() = runBlocking<Unit> {
        archive.merge(listOf(note("a", "тук", now - 100), note("b", "тук", now - 100).copy(versions = listOf(ArchivedVersion("съвсем старо", 7))))); assertThat(archive.merge(listOf(note("a", "по-ново", now - 50).copy(tags = listOf("#x"), background = "color:mint"), note("b", "по-старо", now - 200)))).isEqualTo(1)
        all().run { assertThat(getValue("a").text).isEqualTo("по-ново"); assertThat(getValue("a").tags).containsExactly("#x"); assertThat(getValue("a").versions.map { it.text }).containsExactly("тук"); assertThat(getValue("b").text).isEqualTo("тук"); assertThat(getValue("b").versions.map { it.text }).containsExactly("съвсем старо", "по-старо") }
    }
    @Test fun noMoreThanThreeStayInSightAndTwentyVersions() = runBlocking<Unit> {
        archive.merge(List(5) { note("$it", "цел $it").copy(pinnedAt = 100L + it) } + note("v", "много").copy(versions = List(30) { ArchivedVersion("в$it", it.toLong()) })); assertThat(diary.notes.pinned.first().map { it.note.text }).containsExactly("цел 2", "цел 3", "цел 4"); assertThat(all().getValue("v").versions.map { it.savedAt }.min()).isEqualTo(10)
    }
    @Test fun whatMakesNoSenseIsLeftOut() = runBlocking<Unit> {
        for (bad in listOf(note("", "без име"), note("x", "ден?").copy(day = "вчера"), note("y", "отдавна изтрит").copy(deletedAt = now - 31.days.inWholeMilliseconds))) assertWithMessage(bad.text).that(archive.merge(listOf(bad))).isEqualTo(0); assertThat(archive.read()).isEmpty()
        archive.merge(listOf(note("z", "час").copy(minute = 5_000))); assertThat(all().getValue("z").minute).isEqualTo(1439); diary.db.notes().add(com.nmp90.mysimplediary.database.NoteRow(text = " ", date = 1, uuid = "old", day = "2020-01-01", writtenAt = 1, updatedAt = 1)); assertThat(all()).doesNotContainKey("old")
    }
    @Test fun allOrNothing() = runBlocking<Unit> { assertThat(runCatching { archive.merge(listOf(note("a", "добър"), note("b", "лош").copy(tags = listOf("#1", "#1")), note("c", "x").copy(level = 1))) }.isSuccess).isTrue(); assertThat(all()).hasSize(3) }
}
