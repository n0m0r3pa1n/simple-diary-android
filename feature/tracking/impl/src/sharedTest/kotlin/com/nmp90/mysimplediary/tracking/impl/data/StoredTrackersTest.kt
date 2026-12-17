package com.nmp90.mysimplediary.tracking.impl.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.database.DiaryFile
import com.nmp90.mysimplediary.database.NoteRow
import com.nmp90.mysimplediary.tracking.api.domain.ArchivedTracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StoredTrackersTest {
    private val clock = FakeClock(); private lateinit var db: DiaryDatabase; private val trackers by lazy { StoredTrackers(db, clock) }
    @Before fun open() { val file = DiaryFile(ApplicationProvider.getApplicationContext<Context>(), clock, DiaryDispatchers()); file.file.parentFile!!.run { deleteRecursively(); mkdirs() }; db = file.database() }
    @After fun close() = db.close()
    private suspend fun mine() = trackers.mine.first().map { it.id }
    private suspend fun all() = trackers.all.first()
    private suspend fun mark(id: String) = db.notes().add(NoteRow(text = "", date = 0, uuid = id, day = "2026-12-14", writtenAt = 0, updatedAt = 0, trackerId = id, level = 3))

    @Test fun aNewDiaryAsksAboutThree() = runBlocking<Unit> { assertThat(mine()).containsExactly("feeling", "sleep", "food").inOrder(); assertThat(all()).hasSize(9); assertThat(all().map { it.character }.toSet()).hasSize(9) }
    @Test fun startingAndStopping() = runBlocking<Unit> {
        assertThat(trackers.start("water")).isTrue(); trackers.stop("sleep"); assertThat(mine()).containsExactly("feeling", "food", "water").inOrder(); assertThat(trackers.start("sleep")).isTrue(); assertThat(mine().last()).isEqualTo("sleep")
        assertThat(trackers.start("sleep")).isTrue(); assertThat(trackers.start("dragon")).isFalse(); assertThat(mine()).hasSize(4)
    }
    @Test fun theyGoIntoABackupAndComeBack() = runBlocking<Unit> {
        val archive = StoredTrackersArchive(db); val id = trackers.make("Китара", "sun", 2)!!; val saved = archive.read(); trackers.make("Пиано", "heart", 1, id); archive.merge(saved); assertThat(trackers.mine.first().last().name).isEqualTo(Words.Plain("Пиано"))
        archive.merge(saved.map { if (it.id == id) it.copy(name = "Барабани", updatedAt = Long.MAX_VALUE) else it } + List(4) { ArchivedTracker("own-$it", "Нещо $it", "", "drop", 0, 50 + it, true, 9) }); assertThat(trackers.mine.first().map { it.name }).contains(Words.Plain("Барабани")); assertThat(mine()).hasSize(Trackers.MAX); assertThat(all().map { it.id }).containsAtLeast("own-0", "own-1", "own-2", "own-3")
    }
    @Test fun theSixthIsRefused() = runBlocking<Unit> { trackers.start("water"); trackers.start("calm"); assertThat(trackers.start("energy")).isFalse(); assertThat(trackers.make("Китара", "sun", 0)).isNull(); assertThat(mine()).hasSize(Trackers.MAX) }
    @Test fun nothingMayBeFollowed() = runBlocking<Unit> { for (t in listOf("feeling", "sleep", "food")) trackers.stop(t); assertThat(mine()).isEmpty(); assertThat(all()).hasSize(9) }
    @Test fun theOrderIsThePersons() = runBlocking<Unit> { trackers.move("food", 0); assertThat(mine()).containsExactly("food", "feeling", "sleep").inOrder(); trackers.move("food", 99); assertThat(mine().last()).isEqualTo("food"); trackers.move("dragon", 0); trackers.move("water", 0); assertThat(mine()).hasSize(3) }
    @Test fun anOwnOneIsMadeAndChanged() = runBlocking<Unit> {
        val id = trackers.make("  Китара ", "sun", 2)!!; assertThat(trackers.mine.first().last().run { listOf(name, character, tint, own) }).isEqualTo(listOf(Words.Plain("Китара"), "sun", 2, true))
        assertThat(trackers.make("Пиано", "heart", 1, id)).isEqualTo(id); assertThat(mine()).hasSize(4); assertThat(trackers.mine.first().last().name).isEqualTo(Words.Plain("Пиано")); assertThat(trackers.make("я".repeat(50), "cat", 0)).isNotNull(); assertThat((trackers.mine.first().last().name as Words.Plain).text).hasLength(Trackers.LONGEST_NAME)
    }
    @Test fun aStoppedOwnOneStaysOnlyWhenAnEntryNeedsIt() = runBlocking<Unit> { val used = trackers.make("Китара", "sun", 0)!!; val never = trackers.make("Грешка", "sun", 0)!!; mark(used); trackers.stop(used); trackers.stop(never); assertThat(all().map { it.id }).contains(used); assertThat(all().map { it.id }).doesNotContain(never); assertThat(all()).hasSize(10) }
    @Test fun onlyWhatChangedHasANewMoment() = runBlocking<Unit> { trackers.start("water"); val before = db.trackers().all().associate { it.id to it.updatedAt }; clock.advance(kotlin.time.Duration.parse("1h")); trackers.stop("water"); val after = db.trackers().all().associate { it.id to it.updatedAt }; assertThat(after.filter { before[it.key] != it.value }.keys).containsExactly("water") }
    @Test fun aReadyOneThatCameLaterIsOffered() = runBlocking<Unit> { trackers.move("food", 0); db.trackers().run { forget("health") }; assertThat(all().map { it.id }).contains("health"); assertThat(mine()).hasSize(3) }
    @Test fun theAverageOfADay() { assertThat(Trackers.average(emptyList())).isNull(); assertThat(Trackers.average(listOf(2, 5))).isEqualTo(3.5); assertThat(listOf(1.0, 1.49, 1.5, 3.5, 4.9, 5.0).map(Trackers::level)).containsExactly(1, 1, 2, 4, 5, 5).inOrder() }
}
