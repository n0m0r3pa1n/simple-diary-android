package com.nmp90.mysimplediary.calendar.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable public data object CalendarKey : NavKey

/** Everything of one day. */
@Serializable public data class DayKey(val day: LocalDate) : NavKey
