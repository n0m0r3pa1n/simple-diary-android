package com.nmp90.mysimplediary.settings.api.domain

import androidx.navigation3.runtime.NavKey
import com.nmp90.mysimplediary.base.Words
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** The groups of the settings screen, in their order. [Offer] has no title and stands out. */
public enum class SettingsGroup { Offer, YourDay, HowItLooks, Privacy, YourData, About }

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
    /** A line that has no meaning now is not there at all. */
    public val shown: Flow<Boolean> = flowOf(true),
    /** One short word beside the line, such as that it comes with Plus. */
    public val badge: Flow<Words?> = flowOf(null),
) {
    public enum class Icon { Palette, Home, Letter, Question, Smile, Bell, Lock, Hidden, Data, Deleted, Card, Icons, Cloud }

    public sealed interface Action {
        public data class Open(val key: NavKey) : Action
        public class Switch(public val on: Flow<Boolean>, public val set: suspend (Boolean) -> Unit) : Action
    }
}
