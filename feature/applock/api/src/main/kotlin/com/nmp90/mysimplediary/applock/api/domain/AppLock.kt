package com.nmp90.mysimplediary.applock.api.domain

import kotlinx.coroutines.flow.Flow

/** Whether the diary asks who opens it. */
public interface AppLock {
    public val on: Flow<Boolean>
    /** Whether the list of recent apps shows an empty page instead of the diary. */
    public val hidden: Flow<Boolean>
}
