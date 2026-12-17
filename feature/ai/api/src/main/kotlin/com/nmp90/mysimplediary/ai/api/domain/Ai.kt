package com.nmp90.mysimplediary.ai.api.domain

import kotlinx.coroutines.flow.Flow

/** An entry and how close it is to what was asked, where 1 is the same. */
public data class Near(val note: Long, val closeness: Double)

/** Finds entries by what they mean. Everything happens on the phone, and only while the diary is open. */
public interface Meaning {
    /** False where nobody has turned it on, and on a phone that cannot. Then [near] finds nothing. */
    public val ready: Flow<Boolean>
    /** Grows each time everything written so far has been read. Whoever shows what is [near] looks again then. */
    public val caughtUp: Flow<Int>
    /** The closest first, only those that are really close, and only [among] the given entries when there are any given. */
    public suspend fun near(question: String, among: Set<Long>? = null, most: Int = 8): List<Near>
}

/** Writes a few sentences from what it is given. It sees nothing else of the diary. */
public interface Teller {
    /** False without the model, without Diary Plus, and in a language it does not write well. */
    public val ready: Flow<Boolean>
    /** What has been written so far, longer each time, and at the end once more as [Told.whole]. Without that end it was interrupted: the phone could not do it or got too hot, or the person left the diary. */
    public fun tell(facts: String): Flow<Told>
}

public data class Told(val text: String, val whole: Boolean)
