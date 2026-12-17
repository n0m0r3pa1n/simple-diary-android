package com.nmp90.mysimplediary.tracking.api.domain

import kotlinx.serialization.Serializable
import com.nmp90.mysimplediary.base.Words
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

/** Something the person keeps track of with five faces. [character] and [tint] say who shows it. [own] ones were made by the person. */
public data class Tracker(val id: String, val name: Words, val question: Words, val character: String, val tint: Int = 0, val own: Boolean = false)

public interface Trackers {
    /** What is asked about now, in the person's order. Never more than [MAX]. */
    public val mine: Flow<List<Tracker>>
    /** Everything there is, first [mine]. Entries keep what they were marked with, even when it is no longer asked about. */
    public val all: Flow<List<Tracker>>

    /** False when there are [MAX] already. */
    public suspend fun start(id: String): Boolean
    public suspend fun stop(id: String)
    /** Puts it at [place] among [mine], counted from 0. */
    public suspend fun move(id: String, place: Int)
    /** Makes a new one and starts it, or changes the own one with this [id]. Null when there are [MAX] already. */
    public suspend fun make(name: String, character: String, tint: Int, id: String? = null): String?

    public companion object {
        public const val MAX: Int = 5
        public const val LONGEST_NAME: Int = 20
        /** The one an entry is asked about first. */
        public const val FEELING: String = "feeling"

        /** The face for a day with several marks. A day without any has no average and therefore no face. */
        public fun level(average: Double): Int = average.roundToInt().coerceIn(1, 5)
        public fun average(levels: List<Int>): Double? = if (levels.isEmpty()) null else levels.average()
    }
}

/** One thing to follow, as it goes into a backup. The names of the fields are in people's backups and never change. */
@Serializable public data class ArchivedTracker(val id: String, val name: String, val question: String, val character: String, val tint: Int, val position: Int, val active: Boolean, val updatedAt: Long)

/** All of them at once, for a backup and for bringing one back. Of two that are the same the newer stays. */
public interface TrackersArchive { public suspend fun read(): List<ArchivedTracker>; public suspend fun merge(trackers: List<ArchivedTracker>) }
