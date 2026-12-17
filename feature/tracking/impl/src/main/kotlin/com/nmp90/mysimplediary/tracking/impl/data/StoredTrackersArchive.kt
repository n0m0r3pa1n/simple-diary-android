package com.nmp90.mysimplediary.tracking.impl.data

import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.database.TrackerRow
import com.nmp90.mysimplediary.tracking.api.domain.ArchivedTracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.tracking.api.domain.TrackersArchive
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

@Inject @ContributesBinding(AppScope::class)
class StoredTrackersArchive(private val db: DiaryDatabase) : TrackersArchive {
    override suspend fun read(): List<ArchivedTracker> = db.trackers().all().map { ArchivedTracker(it.id, it.name, it.question, it.character, it.tint, it.position, it.active, it.updatedAt) }
    override suspend fun merge(trackers: List<ArchivedTracker>) = withContext(NonCancellable) { db.together {
        val mine = db.trackers().all().associateBy { it.id }
        val all = (mine + trackers.filter { t -> t.id.isNotBlank() && mine[t.id].let { it == null || t.updatedAt > it.updatedAt } }.associate { it.id to TrackerRow(it.id, it.name, it.question, it.character, it.tint, it.position, it.active, it.updatedAt) }).values.sortedWith(compareBy({ it.position }, { it.id }))
        // No more at once than a person can follow. The others are there, switched off.
        var active = 0; db.trackers().put(all.map { r -> if (r.active && ++active > Trackers.MAX) r.copy(active = false) else r })
    } }
}
