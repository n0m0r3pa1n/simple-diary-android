package com.nmp90.mysimplediary.ai.impl.data

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Whether the person is looking at the diary. Nothing is read or written by a model while they are not. */
class InSight(val seen: StateFlow<Boolean>) {
    companion object {
        /** Android knows it from the first moment of the app. Whoever only listened for screens that open would miss one that is open already. */
        fun ofThisApp(scope: CoroutineScope): InSight = ProcessLifecycleOwner.get().lifecycle.currentStateFlow.let { now -> InSight(now.map { it.isAtLeast(Lifecycle.State.STARTED) }.stateIn(scope, SharingStarted.Eagerly, now.value.isAtLeast(Lifecycle.State.STARTED))) }
    }
}
