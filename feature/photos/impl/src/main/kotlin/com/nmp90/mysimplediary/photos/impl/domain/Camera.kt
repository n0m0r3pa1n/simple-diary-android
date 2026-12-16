package com.nmp90.mysimplediary.photos.impl.domain

/** The phone's own camera app. */
interface Camera {
    val there: Boolean
    /** A new empty place for one photo, as an address that the camera may write to. */
    fun film(): String
    fun clear()
}
