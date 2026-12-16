package com.nmp90.mysimplediary.notes.api.domain

import com.nmp90.mysimplediary.base.Outcome
import kotlinx.coroutines.flow.StateFlow

/** The moment in which the diary is opened and, the first time after the old app, its notes are brought over. */
public interface DiaryOpening {
    public val state: StateFlow<State>
    /** Opens, or tries again after [State.Failed]. */
    public suspend fun open()
    /** Every old note as Markdown text, readable even when the diary is not. */
    public suspend fun oldNotes(): Outcome<String>

    public sealed interface State {
        public data object Opening : State
        public data object Ready : State
        /** Nothing is lost: the old file is as it was. */
        public data class Failed(val reason: Outcome.Reason) : State
    }
}
