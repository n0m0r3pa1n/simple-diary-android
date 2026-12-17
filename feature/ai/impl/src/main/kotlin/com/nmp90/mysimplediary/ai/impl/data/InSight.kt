package com.nmp90.mysimplediary.ai.impl.data

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Whether the person is looking at the diary. Nothing is read or written by a model while they are not. */
@Inject @SingleIn(AppScope::class)
class InSight(context: Context) {
    private val now = MutableStateFlow(0); val screens: StateFlow<Int> = now
    init {
        (context.applicationContext as Application).registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) { now.value++ }
            override fun onActivityStopped(activity: Activity) { now.value = (now.value - 1).coerceAtLeast(0) }
            override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
