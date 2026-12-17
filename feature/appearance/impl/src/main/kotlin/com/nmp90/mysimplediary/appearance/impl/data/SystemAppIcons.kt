package com.nmp90.mysimplediary.appearance.impl.data

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcon
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcons
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Inject @ContributesBinding(AppScope::class)
class SystemAppIcons(private val preferences: Preferences) : AppIcons {
    override val now: Flow<AppIcon> = preferences.watch(ICON)
    override suspend fun use(icon: AppIcon) = withContext(NonCancellable) { preferences.set(ICON, icon) }
    private companion object { val ICON = Preference.choice("look.icon", AppIcon.House, AppIcon.entries) { it.id } }
}

/**
 * Each icon is an entrance of its own, of which the phone knows only the one that is on. Android closes an app when the entrance it was opened by is taken away,
 * so the icon changes when the person has left the diary, and not while they only choose a photo or a file for it.
 */
@Inject @ContributesIntoSet(AppScope::class)
class Entrances(private val context: Context, private val icons: AppIcons) : StartTask {
    // The house keeps the name of the old app's first screen; see the manifest.
    private fun entrance(icon: AppIcon) = ComponentName(context.packageName, if (icon == AppIcon.House) "com.nmp90.mysimplediary.MainActivity" else "com.nmp90.mysimplediary.icon.${icon.id}")

    override suspend fun run() = leaving().conflate().collect { open(icons.now.first()) }

    internal fun open(icon: AppIcon) {
        val phone = context.packageManager; fun set(i: AppIcon, on: Boolean) = phone.setComponentEnabledSetting(entrance(i), if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        val now = AppIcon.entries.filter { phone.getComponentEnabledSetting(entrance(it)).let { s -> s == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || s == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && it == AppIcon.House } }
        if (now == listOf(icon)) return
        // First the new one, so that there is never a moment without an icon.
        set(icon, true); for (i in now) if (i != icon) set(i, false)
    }

    private fun leaving(): Flow<Unit> = callbackFlow {
        val app = context.applicationContext as Application
        val watch = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStopped(activity: Activity) { if (!activity.isChangingConfigurations && alone()) trySend(Unit) }
            override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        }
        app.registerActivityLifecycleCallbacks(watch); awaitClose { app.unregisterActivityLifecycleCallbacks(watch) }
    }
    /** No screen of another app, such as the camera, stands over ours and is about to come back to it. */
    private fun alone() = context.getSystemService(ActivityManager::class.java).appTasks.all { t -> runCatching { t.taskInfo?.topActivity?.packageName }.getOrNull().let { it == null || it == context.packageName } }
}
