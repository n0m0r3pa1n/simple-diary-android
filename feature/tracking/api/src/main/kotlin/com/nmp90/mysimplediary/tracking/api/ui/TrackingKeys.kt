package com.nmp90.mysimplediary.tracking.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/** "How did you sleep?": five faces and a few words, for now or for a past [day]. */
@Serializable public data class TrackKey(val tracker: String, val day: LocalDate? = null) : NavKey

/** "What you keep track of". */
@Serializable public data object TrackersKey : NavKey

/** "Make your own", or a change to one the person made. */
@Serializable public data class OwnTrackerKey(val id: String? = null) : NavKey
