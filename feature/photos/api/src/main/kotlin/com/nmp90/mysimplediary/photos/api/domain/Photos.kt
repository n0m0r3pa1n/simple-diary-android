package com.nmp90.mysimplediary.photos.api.domain

import com.nmp90.mysimplediary.base.Outcome
import kotlinx.coroutines.flow.Flow

/** The photos of the diary. An entry holds only an id; the picture is a file of the app, made small and without the place it was taken at. */
public interface Photos {
    /** Copies what the person chose at [address]. Returns its id, or a reason that can be said. */
    public suspend fun add(address: String): Outcome<String>
    /** Where the picture is, or null when this phone does not have it. */
    public fun path(id: String): String?

    /** Puts back a photo that the diary had before, under its own id. False when there is no room. */
    public suspend fun keep(id: String, picture: ByteArray): Boolean

    /** Photos chosen for [place], each handed over once. The editor listens here, because it is not on the screen while a photo is being chosen. */
    public fun chosenFor(place: String): Flow<String>
    public fun hand(place: String, id: String)
}
