package com.nmp90.mysimplediary.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao interface TrackersDao {
    @Query("SELECT * FROM trackers ORDER BY position, id") fun watch(): Flow<List<TrackerRow>>
    @Query("SELECT * FROM trackers ORDER BY position, id") suspend fun all(): List<TrackerRow>
    @Upsert suspend fun put(rows: List<TrackerRow>)
    /** Only one that no entry mentions, not even a deleted one that may come back. */
    @Query("DELETE FROM trackers WHERE id = :id AND id NOT IN (SELECT trackerId FROM notes WHERE trackerId IS NOT NULL)") suspend fun forget(id: String)
}
