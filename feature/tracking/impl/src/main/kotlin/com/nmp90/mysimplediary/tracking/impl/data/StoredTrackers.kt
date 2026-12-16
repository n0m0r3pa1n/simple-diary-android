package com.nmp90.mysimplediary.tracking.impl.data

import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.database.TrackerRow
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.tracking.api.domain.Trackers.Companion.MAX
import com.nmp90.mysimplediary.tracking.impl.R
import com.nmp90.mysimplediary.tracking.impl.domain.Ready
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Inject @ContributesBinding(AppScope::class)
class StoredTrackers(private val db: DiaryDatabase, private val clock: DiaryClock) : Trackers {
    private val rows = db.trackers()
    override val mine: Flow<List<Tracker>> = rows.watch().map { whole(it).filter(TrackerRow::active).map(::shown) }.distinctUntilChanged()
    override val all: Flow<List<Tracker>> = rows.watch().map { whole(it).sortedByDescending(TrackerRow::active).map(::shown) }.distinctUntilChanged()

    /** A new diary has no rows yet, and an older one may lack a ready one that came later. */
    private fun whole(rows: List<TrackerRow>): List<TrackerRow> = rows + Ready.entries.filter { r -> rows.none { it.id == r.id } }.map { TrackerRow(it.id, "", "", it.character, 0, (if (rows.isEmpty()) 0 else 1_000) + it.ordinal, rows.isEmpty() && it in Ready.FIRST, 0) }

    private suspend fun <T> change(how: suspend (List<TrackerRow>) -> Pair<List<TrackerRow>, T>): T = withContext(NonCancellable) { db.together {
        val before = whole(rows.all()); val (after, answer) = how(before); val now = clock.now().toEpochMilliseconds(); val old = before.associateBy { it.id }
        val numbered = after.sortedByDescending(TrackerRow::active).mapIndexed { i, r -> r.copy(position = i) }
        rows.put(numbered.map { if (it == old[it.id]?.copy(updatedAt = it.updatedAt)) it else it.copy(updatedAt = now) }); answer
    } }

    override suspend fun start(id: String): Boolean = change { all -> if (all.count { it.active } >= MAX || all.none { it.id == id && !it.active }) all to all.any { it.id == id && it.active } else (all.filter { it.active } + all.first { it.id == id }.copy(active = true) + all.filter { !it.active && it.id != id }) to true }
    override suspend fun stop(id: String) { change { all -> all.map { if (it.id == id) it.copy(active = false) else it } to Unit }; if (Ready.of(id) == null) withContext(NonCancellable) { rows.forget(id) } }
    override suspend fun move(id: String, place: Int) = change { all -> val mine = all.filter { it.active }.toMutableList(); val one = mine.firstOrNull { it.id == id }; if (one != null) { mine -= one; mine.add(place.coerceIn(0, mine.size), one) }; (mine + all.filter { !it.active }) to Unit }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun make(name: String, character: String, tint: Int, id: String?): String? = change { all ->
        val old = id?.let { i -> all.firstOrNull { it.id == i && Ready.of(i) == null } }; val clean = name.trim().take(Trackers.LONGEST_NAME)
        when {
            old != null -> all.map { if (it.id == id) it.copy(name = clean, character = character, tint = tint) else it } to id
            all.count { it.active } >= MAX -> all to null
            else -> "own-${Uuid.random().toHexString()}".let { new -> (all.filter { it.active } + TrackerRow(new, clean, "", character, tint, 0, true, 0) + all.filter { !it.active }) to new }
        }
    }

    private fun shown(r: TrackerRow): Tracker {
        val ready = Ready.of(r.id) ?: return Tracker(r.id, Words.Plain(r.name), Words.Res(R.string.ask_own, listOf(r.name)), r.character, r.tint, true)
        val (name, ask) = when (ready) {
            Ready.Feeling -> R.string.ready_feeling to R.string.ask_feeling; Ready.Sleep -> R.string.ready_sleep to R.string.ask_sleep; Ready.Food -> R.string.ready_food to R.string.ask_food
            Ready.Energy -> R.string.ready_energy to R.string.ask_energy; Ready.Movement -> R.string.ready_movement to R.string.ask_movement; Ready.Calm -> R.string.ready_calm to R.string.ask_calm
            Ready.Water -> R.string.ready_water to R.string.ask_water; Ready.Habit -> R.string.ready_habit to R.string.ask_habit; Ready.Health -> R.string.ready_health to R.string.ask_health
        }
        return Tracker(r.id, Words.Res(name), Words.Res(ask), r.character, r.tint)
    }
}
