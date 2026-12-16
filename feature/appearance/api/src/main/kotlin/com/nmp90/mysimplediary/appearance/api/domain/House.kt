package com.nmp90.mysimplediary.appearance.api.domain

import kotlinx.coroutines.flow.Flow

/** Where the house stands. It stays there until the person moves it, whatever the season. */
public interface House {
    /** The id of a place, such as "hills". A name this version does not know is shown as the hills. */
    public val place: Flow<String>
    public suspend fun move(place: String)
}

/** The letters of the diary. */
public interface Letters {
    /** The font new entries start with, or null for the usual one. Entries keep the font they have. */
    public val forNewEntries: Flow<String?>
    /** The size the person reads at. The same for all entries. */
    public val size: Flow<Int>
    public suspend fun useForNewEntries(font: String?)
    public suspend fun setSize(size: Int)
}
