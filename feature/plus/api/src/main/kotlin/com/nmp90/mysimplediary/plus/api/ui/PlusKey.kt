package com.nmp90.mysimplediary.plus.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Opens Diary Plus because of something in particular, or from the settings, where the person went to look for it. Never by itself. [restore] looks for what was bought before. */
@Serializable public data class PlusKey(val wanted: Wanted? = null, val restore: Boolean = false) : NavKey {
    @Serializable public enum class Wanted { Place, Background, Font, Photos, OwnPhoto, OwnFont, AppIcon, Reminders, Questions, Templates, Backup, Insights, OnThisDay, Book, Answers }
}
