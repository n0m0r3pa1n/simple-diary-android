package com.nmp90.mysimplediary.notes.impl.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.notes.api.domain.DayFact
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening.State
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.notes.api.domain.Track
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.measureTime

@RunWith(AndroidJUnit4::class)
class StoredSearchTest {
    @Test fun aPhotoIsInUseWhileAnyVersionShowsIt() = runBlocking<Unit> {
        val inUse = StoredPhotosInUse(diary.db); val id = diary.notes.save(NoteDraft(text = "а\n\n![x](photo:1)\n\n![](photo:2)"))!!; diary.clock.advance(kotlin.time.Duration.parse("1h")); diary.notes.save(NoteDraft(id, text = "а\n\n![](photo:2)")); assertThat(inUse.ids()).containsExactly("1", "2")
        diary.trash.delete(id); assertThat(inUse.ids()).containsExactly("1", "2"); diary.trash.erase(id); assertThat(inUse.ids()).isEmpty()
    }
    @Test fun theSameDayInOtherYears() = runBlocking<Unit> {
        val memories = StoredMemories(diary.db); suspend fun of(y: Int, m: Int, d: Int) = memories.of(LocalDate(y, m, d)).first().map { it.text }
        assertThat(memories.first.first()).isNull(); for ((day, t) in listOf(LocalDate(2024, 12, 14) to "две", LocalDate(2025, 12, 14) to "една", LocalDate(2025, 12, 13) to "друг ден", LocalDate(2026, 12, 14) to "днес", LocalDate(2024, 2, 29) to "високосен", LocalDate(2025, 2, 28) to "обикновен")) diary.notes.save(NoteDraft(day = day, text = t))
        assertThat(of(2026, 12, 14)).containsExactly("една", "две").inOrder(); assertThat(of(2026, 2, 28)).containsExactly("обикновен", "високосен").inOrder(); assertThat(of(2028, 2, 28)).containsExactly("обикновен"); assertThat(of(2028, 2, 29)).containsExactly("високосен"); assertThat(memories.first.first()).isEqualTo(LocalDate(2024, 2, 29))
    }
    @Test fun theWholeDiaryIsReadFromTheOldest() = runBlocking<Unit> { val whole = StoredWholeDiary(diary.db); diary.notes.save(NoteDraft(text = "б")); diary.notes.save(NoteDraft(day = LocalDate(2026, 12, 1), text = "а")); diary.notes.begin(NoteDraft(uuid = "n")); diary.trash.delete(diary.notes.save(NoteDraft(text = "изтрит"))!!); assertThat(whole.entries().map { it.text }).containsExactly("а", "б").inOrder(); assertThat(whole.entries().map { it.uuid }.toSet()).hasSize(2); assertThat(whole.size.first()).isEqualTo(2) }
    @get:Rule val diary = DiaryRule()
    private val search by lazy { StoredSearch(diary.db) }
    private suspend fun write(text: String, day: LocalDate? = null, vararg tags: String, track: Track? = null) = diary.notes.save(NoteDraft(day = day, text = text, tags = tags.toList(), track = track))!!
    private suspend fun found(q: SearchQuery) = search.search(q).first().map { it.note.text }
    private suspend fun found(words: String) = found(SearchQuery(words))

    @Test fun aWordIsFoundByItsBeginningWhateverTheCase() = runBlocking<Unit> {
        write("Дълга РАЗХОДКА в парка"); write("Walked home"); write("мой ден"); write("Café и Ёлка")
        for ((words, text) in mapOf("разход" to "Дълга РАЗХОДКА в парка", "ПАРК дъл" to "Дълга РАЗХОДКА в парка", "walk" to "Walked home", "Мой" to "мой ден", "café" to "Café и Ёлка")) assertWithMessage(words).that(found(words)).containsExactly(text)
        for (words in listOf("одка", "парк дом", "мои")) assertWithMessage(words).that(found(words)).isEmpty()
    }
    @Test fun nothingTypedCanBreakTheSearch() = runBlocking<Unit> { write("той каза \"не\" AND *си* тръгна"); for (w in listOf("\"", "не\"", "AND", "си*", "(", "NEAR/2", "-не", "каза:не", "'")) assertWithMessage(w).that(runCatching { found(w) }.exceptionOrNull()).isNull(); assertThat(found("\"не\" OR")).isEmpty(); assertThat(found("каза \"не\"")).hasSize(1) }
    @Test fun noWordsFindNothing() = runBlocking<Unit> { write("x"); for (w in listOf("", "  ", "!?", "...")) assertWithMessage(w).that(found(w)).isEmpty() }
    @Test fun allPartsMustMatch() = runBlocking<Unit> {
        write("бягах #sport с @Ана", track = Track("feeling", 5)); write("плувах #sport", LocalDate(2026, 11, 2), track = Track("feeling", 2)); write("![](photo:abc)\nбягах в планината"); write("спах", track = Track("sleep", 5))
        assertThat(found(SearchQuery(tags = setOf("#sport")))).hasSize(2); assertThat(found(SearchQuery(tags = setOf("#sport", "@Ана")))).hasSize(1); assertThat(found(SearchQuery("бягах", tags = setOf("#sport")))).hasSize(1)
        assertThat(found(SearchQuery(tracker = "feeling", levels = setOf(5)))).containsExactly("бягах #sport с @Ана"); assertThat(found(SearchQuery(tracker = "feeling", levels = setOf(1, 2, 5)))).hasSize(2); assertThat(found(SearchQuery(withPhotos = true))).hasSize(1)
        assertThat(found(SearchQuery(from = LocalDate(2026, 12, 1), tags = setOf("#sport")))).hasSize(1); assertThat(found(SearchQuery(to = LocalDate(2026, 11, 30)))).containsExactly("плувах #sport")
    }
    @Test fun theFoundWordsAreMarked() = runBlocking<Unit> { write("# Разходка\nДълга **разходка** в парка"); val hit = search.search(SearchQuery("разход")).first().single(); assertThat(hit.title).isEqualTo("Разходка"); assertThat(hit.titleMarks).containsExactly(0..5); assertThat(hit.snippet).isEqualTo("Дълга разходка в парка"); assertThat(hit.marks.map { hit.snippet.substring(it) }).containsExactly("разход") }
    @Test fun aChangedEntryIsFoundByItsNewWords() = runBlocking<Unit> { val id = write("ябълка"); diary.notes.save(NoteDraft(id, text = "круша")); assertThat(found("ябълка")).isEmpty(); assertThat(found("круша")).hasSize(1) }
    @Test fun fiveThousandEntriesAreSearchedAtOnce() = runBlocking<Unit> {
        diary.db.together { for (i in 0 until 5000) diary.db.notes().add(com.nmp90.mysimplediary.database.NoteRow(text = "ден $i с много думи и ${if (i % 500 == 0) "рядкост" else "нищо"} " + "текст ".repeat(40), date = i.toLong(), uuid = "$i", day = LocalDate.fromEpochDays(15000 + i).toString(), writtenAt = 0, updatedAt = 0)) }
        found("рядкост"); val time = measureTime { assertThat(found("рядкост")).hasSize(10) }; assertWithMessage("took $time").that(time.inWholeMilliseconds).isLessThan(500)
    }

    @Test fun aDayIsTheAverageOfWhatWasTracked() = runBlocking<Unit> {
        val day = LocalDate(2026, 12, 14); write("", track = Track("feeling", 2)); write("по-добре", track = Track("feeling", 5)); write("", track = Track("sleep", 1)); write("само текст"); write("вчера", LocalDate(2026, 12, 13))
        assertThat(StoredDayFacts(diary.db).between(LocalDate(2026, 12, 1), LocalDate(2026, 12, 31)).first()).isEqualTo(mapOf(day to DayFact(4, mapOf("feeling" to 3.5, "sleep" to 1.0)), LocalDate(2026, 12, 13) to DayFact(1)))
    }

    @Test fun openingTellsWhenItIsReadyOrWhyNot() = runBlocking<Unit> {
        StoredOpening(diary.db, diary.file, DiaryDispatchers()).run { assertThat(state.value).isEqualTo(State.Opening); open(); assertThat(state.value).isEqualTo(State.Ready); open(); assertThat(state.value).isEqualTo(State.Ready) }
        diary.db.close(); diary.file.file.writeBytes(ByteArray(8192) { 7 }); val db = diary.file.database()
        StoredOpening(db, diary.file, DiaryDispatchers()).run { open(); assertThat(state.value).isEqualTo(State.Failed(Outcome.Reason.Damaged)); assertThat(oldNotes()).isEqualTo(Outcome.Failed(Outcome.Reason.Damaged)) }; db.close()
    }
}
