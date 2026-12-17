package com.nmp90.mysimplediary.applock.impl.data

import android.app.KeyguardManager
import android.content.Context
import com.nmp90.mysimplediary.applock.api.domain.AppLock
import com.nmp90.mysimplediary.applock.impl.domain.LockChoice
import com.nmp90.mysimplediary.applock.impl.domain.PhoneLock
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

@Inject @ContributesBinding(AppScope::class, binding<LockChoice>()) @ContributesBinding(AppScope::class, binding<AppLock>())
class StoredLock(private val preferences: Preferences) : LockChoice {
    override val on: Flow<Boolean> = preferences.watch(ON)
    override val hidden: Flow<Boolean> = preferences.watch(HIDDEN)
    override suspend fun set(on: Boolean) = withContext(NonCancellable) { preferences.set(ON, on) }
    override suspend fun hide(on: Boolean) = withContext(NonCancellable) { preferences.set(HIDDEN, on) }
    private companion object { val ON = Preference.switch("lock.on", false); val HIDDEN = Preference.switch("lock.hidden", false) }
}

@Inject @ContributesBinding(AppScope::class)
class SystemPhoneLock(private val context: Context) : PhoneLock { override val there: Boolean get() = context.getSystemService(KeyguardManager::class.java).isDeviceSecure }
