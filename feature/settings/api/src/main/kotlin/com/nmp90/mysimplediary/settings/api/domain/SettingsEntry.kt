package com.nmp90.mysimplediary.settings.api.domain

import androidx.navigation3.runtime.NavKey
import com.nmp90.mysimplediary.base.Words
import kotlinx.coroutines.flow.Flow

/** The groups of the settings screen, in their order. */
public enum class SettingsGroup { YourDay, HowItLooks, Privacy, YourData, About }

/** A line that a feature adds to the settings. The settings do not know the features; each brings its own lines. */
public class SettingsEntry(
    public val id: String,
    public val group: SettingsGroup,
    public val position: Int,
    public val icon: Icon,
    public val title: Words,
    /** The current choice in a few words, under the title. */
    public val detail: Flow<Words?>,
    public val action: Action,
) {
    public enum class Icon { Palette, Home, Letter, Question, Smile, Bell, Lock, Hidden, Data, Deleted }

    public sealed interface Action {
        public data class Open(val key: NavKey) : Action
        public class Switch(public val on: Flow<Boolean>, public val set: suspend (Boolean) -> Unit) : Action
    }
}
