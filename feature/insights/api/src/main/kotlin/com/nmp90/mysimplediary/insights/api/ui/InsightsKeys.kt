package com.nmp90.mysimplediary.insights.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The numbers of the diary. */
@Serializable public data object InsightsKey : NavKey

/** "What we noticed". */
@Serializable public data object FindingsKey : NavKey

/** "The days behind it": the entries that one finding was counted from. [finding] is its name. */
@Serializable public data class FindingDaysKey(val finding: String) : NavKey
