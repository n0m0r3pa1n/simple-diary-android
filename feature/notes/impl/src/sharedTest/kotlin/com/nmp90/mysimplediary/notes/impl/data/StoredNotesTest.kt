package com.nmp90.mysimplediary.notes.impl.data

import androidx.paging.testing.asSnapshot
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.database.NoteRow
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.TagSize
import com.nmp90.mysimplediary.notes.api.domain.TagUse
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.notes.api.domain.VersionsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@RunWith(AndroidJUnit4::class)
class StoredNotesTest {
    @get:Rule val diary = DiaryRule()
    private val clock get() = diary.clock; private val notes get() = diary.notes; private val trash get() = diary.trash; private val versions get() = diary.versions
    private val today = LocalDate(2026, 12, 14)
    private suspend fun write(text: String, day: LocalDate? = null, vararg tags: String, track: Track? = null) = notes.save(NoteDraft(day = day, text = text, tags = tags.toList(), track = track))!!
    private suspend fun read(id: Long): Note? = notes.note(id).first()
    private suspend fun edit(id: Long, text: String) { val n = read(id)!!; notes.save(NoteDraft(id, n.day, text, n.tags, n.track)) }

    // ----- writing
    @Test fun anEntryIsKeptAsWritten() = runBlocking<Unit> {
        val id = write("# Ден\nбеше **тих** 🏔️", track = Track("sleep", 4)); val n = read(id)!!
        assertThat(n.copy(id = 0, changed = clock.now(), uuid = "")).isEqualTo(Note(0, today, LocalTime(18, 45), "# Ден\nбеше **тих** 🏔️", track = Track("sleep", 4), changed = clock.now()))
    }
    @Test fun nothingIsMadeForAnEmptyPage() = runBlocking<Unit> { assertThat(notes.save(NoteDraft(text = " \n"))).isNull(); assertThat(notes.save(NoteDraft(tags = listOf("#walk")))).isNull(); assertThat(diary.db.notes().rows()).isEqualTo(0) }
    @Test fun aFaceAloneIsAnEntry() = runBlocking<Unit> { val id = write("", track = Track("feeling", 5)); notes.leave(id); assertThat(notes.ofDay(today).first().single().track).isEqualTo(Track("feeling", 5)) }
    @Test fun theDayIsReadNewestFirst() = runBlocking<Unit> { write("сутрин"); clock.advance(2.seconds); write("обед"); clock.advance(3.hours); write("вечер"); write("вчера", today.minusDay()); assertThat(notes.ofDay(today).first().map { it.text }).containsExactly("вечер", "обед", "сутрин").inOrder() }
    @Test fun anEntryForAPastDayHasNoHour() = runBlocking<Unit> { val id = write("забравих", LocalDate(2026, 12, 7)); assertThat(read(id)!!.run { day to time }).isEqualTo(LocalDate(2026, 12, 7) to null) }
    @Test fun aMovedEntryKeepsItsHour() = runBlocking<Unit> { val id = write("x"); notes.save(NoteDraft(id, LocalDate(2026, 12, 1), "x")); assertThat(read(id)!!.run { day to time }).isEqualTo(LocalDate(2026, 12, 1) to LocalTime(18, 45)); assertThat(notes.ofDay(today).first()).isEmpty() }
    @Test fun tomorrowCannotBeWritten() = runBlocking<Unit> { assertThat(runCatching { write("x", LocalDate(2026, 12, 15)) }.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java) }
    @Test fun travellingMovesNothing() = runBlocking<Unit> { clock.set(LocalDateTime(2026, 12, 14, 23, 50)); val id = write("късно"); clock.travelTo(TimeZone.of("Asia/Tokyo")); assertThat(read(id)!!.run { day to time }).isEqualTo(today to LocalTime(23, 50)) }
    @Test fun whatWasTypedIsKeptEvenWhenTheScreenClosesAtThatMoment() = runBlocking<Unit> { val job = launch { write("почти") }; kotlinx.coroutines.yield(); job.cancel(); job.join(); assertThat(notes.ofDay(today).first()).hasSize(1) }
    @Test fun anUnchangedSaveChangesNothing() = runBlocking<Unit> { val id = write("x", null, "#walk"); val before = read(id); clock.advance(1.hours); notes.save(NoteDraft(id, today, "x", listOf("#walk"))); assertThat(read(id)).isEqualTo(before) }
    @Test fun backgroundAndFontBelongToOneEntry() = runBlocking<Unit> { val a = write("a"); val b = write("b"); notes.setBackground(a, "scene:animal-fox"); notes.setFont(a, "caveat"); assertThat(read(a)!!.run { background to font }).isEqualTo("scene:animal-fox" to "caveat"); assertThat(read(b)!!.run { background to font }).isEqualTo(null to null); notes.setBackground(a, null); edit(a, "a2"); assertThat(read(a)!!.run { background to font }).isEqualTo(null to "caveat") }

    // ----- a new entry before and after its first word
    @Test fun savingTwiceMakesOneEntry() = runBlocking<Unit> { val a = notes.save(NoteDraft(text = "д", uuid = "n1")); val b = notes.save(NoteDraft(text = "ден", uuid = "n1")); assertThat(b).isEqualTo(a); assertThat(notes.find("n1")).isEqualTo(a); assertThat(notes.ofDay(today).first().single().text).isEqualTo("ден"); assertThat(notes.find("n2")).isNull() }
    @Test fun anEntryCanBeginWithItsBackground() = runBlocking<Unit> {
        val id = notes.begin(NoteDraft(uuid = "n1", font = "caveat")); notes.setBackground(id, "color:sage"); assertThat(notes.ofDay(today).first()).isEmpty(); assertThat(notes.begin(NoteDraft(uuid = "n1"))).isEqualTo(id)
        notes.save(NoteDraft(uuid = "n1", text = "ден")); assertThat(notes.ofDay(today).first().single().run { listOf(text, background, font) }).isEqualTo(listOf("ден", "color:sage", "caveat"))
    }
    @Test fun aBackgroundWithoutAWordGoesAway() = runBlocking<Unit> {
        val left = notes.begin(NoteDraft(uuid = "n1")); notes.leave(left); assertThat(diary.db.notes().get(left)).isNull(); assertThat(trash.deleted.first()).isEmpty()
        val closed = notes.begin(NoteDraft(uuid = "n2")); notes.setBackground(closed, "color:sage"); notes.closeLeftEmpty(); assertThat(notes.find("n2")).isEqualTo(closed); clock.advance(2.days); notes.closeLeftEmpty(); assertThat(diary.db.notes().get(closed)).isNull()
    }
    @Test fun whatIsWrittenIsKeptEvenWhenTheEntryWasTidiedAway() = runBlocking<Unit> { val id = notes.begin(NoteDraft(uuid = "n1")); trash.delete(id); trash.erase(id); val again = notes.save(NoteDraft(id, text = "ден", uuid = "n1"))!!; assertThat(read(again)!!.text).isEqualTo("ден"); assertThat(notes.save(NoteDraft(999, text = "x"))).isNull() }
    @Test fun withoutADayAnEntryStaysWhereItIs() = runBlocking<Unit> { val id = write("x", LocalDate(2026, 12, 1)); notes.save(NoteDraft(id, text = "y")); assertThat(read(id)!!.day).isEqualTo(LocalDate(2026, 12, 1)) }

    // ----- leaving an emptied entry
    @Test fun anEmptiedEntryGoesToTheDeletedWithItsLastWords() = runBlocking<Unit> {
        val id = write("важно нещо"); edit(id, ""); assertThat(read(id)!!.text).isEmpty(); assertThat(notes.ofDay(today).first()).isEmpty()
        notes.leave(id); assertThat(read(id)).isNull(); assertThat(trash.deleted.first().single().note.text).isEqualTo("важно нещо")
    }
    @Test fun anEmptiedEntryCanBeWrittenAgainInTheSameSitting() = runBlocking<Unit> { val id = write("едно"); edit(id, " "); edit(id, "друго"); notes.leave(id); assertThat(read(id)!!.text).isEqualTo("друго"); assertThat(trash.deleted.first()).isEmpty() }
    @Test fun whenTheAppWasClosedOnAnEmptiedEntryItIsTidiedNextTime() = runBlocking<Unit> {
        val old = diary.db.notes().add(NoteRow(text = "", date = 0, uuid = "old", day = "2019-06-01", writtenAt = 0, updatedAt = 0)); val id = write("важно"); edit(id, "")
        notes.closeLeftEmpty(); assertThat(trash.deleted.first()).isEmpty(); clock.advance(2.days); notes.closeLeftEmpty(); assertThat(trash.deleted.first().single().note.text).isEqualTo("важно"); assertThat(diary.db.notes().get(old)).isNotNull()
    }

    // ----- what the old app left
    @Test fun emptyNotesOfTheOldAppAreNowhere() = runBlocking<Unit> {
        for (t in listOf("", "  ", "\n\t ")) diary.db.notes().add(NoteRow(text = t, date = 0, uuid = "u${t.length}", day = "2026-12-14", writtenAt = 0, updatedAt = 0))
        assertThat(notes.ofDay(today).first()).isEmpty(); assertThat(notes.before(LocalDate(2027, 1, 1)).asSnapshot()).isEmpty(); assertThat(StoredDayFacts(diary.db).between(today, today).first()).isEmpty(); assertThat(trash.deleted.first()).isEmpty()
    }
    /** Bugs 1 and 2 of the old app: notes of Sunday were lost from the week, and the month began a day early. */
    @Test fun everyDayOfTheWeekAndOfTheMonthIsWhereItBelongs() = runBlocking<Unit> {
        clock.set(LocalDateTime(2026, 12, 31, 23, 59)); for (d in 1..31) diary.db.notes().add(NoteRow(text = "ден $d", date = 0, uuid = "$d", day = LocalDate(2026, 12, d).toString(), writtenAt = 0, updatedAt = 0)); write("стар", LocalDate(2026, 11, 30))
        val facts = StoredDayFacts(diary.db); assertThat(facts.between(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13)).first().keys).hasSize(7); assertThat(facts.between(LocalDate(2026, 12, 1), LocalDate(2026, 12, 31)).first().keys).hasSize(31)
    }

    // ----- tags
    @Test fun tagsComeFromTheRowAndFromTheText() = runBlocking<Unit> { val id = write("Плувах с @Ана, после #спорт.", null, "#friends"); assertThat(read(id)!!.tags).containsExactly("#friends", "#спорт", "@Ана").inOrder(); edit(id, "без тях"); assertThat(read(id)!!.tags).hasSize(3) }
    @Test fun oneSpellingForOneTag() = runBlocking<Unit> { write("a", null, "#Спорт"); write("b #спорт"); write("c", null, "спорт", "#СПОРТ"); assertThat(notes.tags().first()).containsExactly(TagUse("#Спорт", 3)) }
    @Test fun aTagGoesWithItsLastEntry() = runBlocking<Unit> { val a = write("a", null, "#walk"); write("b", null, "#sport"); trash.delete(a); assertThat(notes.tags().first().map { it.tag }).containsExactly("#sport"); trash.restore(a); assertThat(notes.tags().first()).hasSize(2) }
    @Test fun theMostUsedTagIsFirst() = runBlocking<Unit> { write("a", null, "#b"); write("b", null, "#a", "#b"); assertThat(notes.tags().first()).containsExactly(TagUse("#b", 2), TagUse("#a", 1)).inOrder() }
    @Test fun aTagHasItsEntriesAndItsSize() = runBlocking<Unit> {
        write("днес", null, "#sport"); write("миналия месец", LocalDate(2026, 11, 28), "#sport"); write("друго"); assertThat(notes.withTag("#sport").asSnapshot().map { it.text }).containsExactly("днес", "миналия месец").inOrder(); assertThat(notes.sizeOf("#sport").first()).isEqualTo(TagSize(2, 1))
    }

    // ----- earlier days
    @Test fun earlierDaysComeInPages() = runBlocking<Unit> { for (i in 1..70) write("$i", today.minusDay(i)); write("днес"); val all = notes.before(today).asSnapshot { appendScrollWhile { true } }; assertThat(all.map { it.text }).isEqualTo((1..70).map { "$it" }) }

    // ----- pinned
    @Test fun aPinnedGoalKnowsHowFarItIs() = runBlocking<Unit> {
        val id = write("# Да бягам 5 км\n- [x] обувки\n- [ ] 4 км в събота"); assertThat(notes.pin(id)).isTrue(); notes.pinned.test {
            assertThat(awaitItem().single().run { listOf(title, done, total, next) }).isEqualTo(listOf("Да бягам 5 км", 1, 2, "4 км в събота")); edit(id, "# Да бягам 5 км\n- [x] обувки\n- [x] 4 км в събота"); assertThat(awaitItem().single().run { listOf(done, total, next) }).isEqualTo(listOf(2, 2, null))
            clock.advance(1.days); notes.unpin(id); assertThat(awaitItem()).isEmpty(); cancelAndIgnoreRemainingEvents()
        }
    }
    @Test fun onlyThreeAreKeptInSight() = runBlocking<Unit> { val ids = (1..4).map { write("цел $it") }; assertThat(ids.map { notes.pin(it) }).isEqualTo(listOf(true, true, true, false)); assertThat(notes.pin(ids[0])).isTrue(); trash.delete(ids[0]); assertThat(notes.pin(ids[3])).isTrue(); trash.restore(ids[0]); assertThat(notes.pinned.first().map { it.title }).containsExactly("цел 2", "цел 3", "цел 4") }

    // ----- versions
    @Test fun oneSittingIsOneVersion() = runBlocking<Unit> {
        val id = write("първо"); for (i in 1..20) { clock.advance(10.seconds); edit(id, "първо $i") }; assertThat(versions.versions(id).first()).isEmpty()
        clock.advance(2.hours); edit(id, "второ"); clock.advance(1.minutes); edit(id, "второ и още"); assertThat(versions.versions(id).first().map { it.text }).containsExactly("първо 20")
    }
    @Test fun aNewBackgroundDoesNotHideTheOldWords() = runBlocking<Unit> { val id = write("стари думи"); clock.advance(7.days); notes.setBackground(id, "color:sage"); notes.pin(id); edit(id, "нови думи"); assertThat(versions.versions(id).first().single().run { text to written }).isEqualTo("стари думи" to (clock.now() - 7.days)) }
    @Test fun bringingBackCanBeUndone() = runBlocking<Unit> {
        val id = write("А"); clock.advance(1.hours); edit(id, "Б"); val a = versions.versions(id).first().single(); clock.advance(1.minutes); versions.restore(id, a.id); assertThat(read(id)!!.text).isEqualTo("А")
        val b = versions.versions(id).first().first { it.text == "Б" }; clock.advance(1.minutes); versions.restore(id, b.id); assertThat(read(id)!!.text).isEqualTo("Б")
    }
    @Test fun onlyTheLastTwentyAreKept() = runBlocking<Unit> { val id = write("0"); for (i in 1..30) { clock.advance(1.hours); edit(id, "$i") }; assertThat(versions.versions(id).first().map { it.text }).isEqualTo((29 downTo 10).map { "$it" }); assertThat(versions.versions(id).first()).hasSize(VersionsRepository.LIMIT) }
    @Test fun aVersionOfAnotherEntryIsNotBroughtHere() = runBlocking<Unit> { val a = write("а"); clock.advance(1.hours); edit(a, "а2"); val b = write("б"); versions.restore(b, versions.versions(a).first().single().id); assertThat(read(b)!!.text).isEqualTo("б") }

    // ----- deleted
    @Test fun aDeletedEntryIsNowhereAndComesBackWhole() = runBlocking<Unit> {
        val id = write("тайна #x"); notes.setFont(id, "caveat"); val before = read(id)!!; trash.delete(id)
        assertThat(read(id)).isNull(); assertThat(notes.ofDay(today).first()).isEmpty(); assertThat(StoredSearch(diary.db).search(com.nmp90.mysimplediary.notes.api.domain.SearchQuery("тайна")).first()).isEmpty()
        trash.restore(id); assertThat(read(id)!!.copy(changed = before.changed)).isEqualTo(before)
    }
    @Test fun afterThirtyDaysItIsGoneForGood() = runBlocking<Unit> {
        val id = write("x", null, "#walk"); clock.advance(1.hours); edit(id, "y"); trash.delete(id); assertThat(trash.deleted.first().single().daysLeft).isEqualTo(30)
        clock.advance(29.days); trash.eraseOld(); assertThat(trash.deleted.first().single().daysLeft).isEqualTo(1)
        clock.advance(1.days); assertThat(trash.deleted.first()).isEmpty(); trash.eraseOld(); assertThat(diary.db.notes().get(id)).isNull(); assertThat(diary.db.notes().allTags()).isEmpty(); assertThat(versions.versions(id).first()).isEmpty()
    }
    @Test fun onlyADeletedEntryCanBeErased() = runBlocking<Unit> { val id = write("x"); trash.erase(id); assertThat(read(id)).isNotNull(); trash.delete(id); trash.erase(id); assertThat(diary.db.notes().get(id)).isNull() }
    @Test fun theDiaryTidiesItselfEachNewDay() = runBlocking<Unit> {
        val id = write("x"); trash.delete(id); clock.advance(30.days - 1.hours); val tidying = launch { Tidying(notes, trash, clock).run() }; kotlinx.coroutines.delay(300); assertThat(diary.db.notes().get(id)).isNotNull(); tidying.cancel()
        clock.advance(2.hours); val next = launch { Tidying(notes, trash, clock).run() }; kotlinx.coroutines.withTimeout(5_000) { while (diary.db.notes().get(id) != null) kotlinx.coroutines.delay(20) }; next.cancel()
    }

    private fun LocalDate.minusDay(n: Int = 1) = LocalDate.fromEpochDays(toEpochDays() - n)
}
