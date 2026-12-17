package com.nmp90.mysimplediary.applock.impl.di

import android.os.Build
import com.nmp90.mysimplediary.applock.impl.R
import com.nmp90.mysimplediary.applock.impl.domain.Guard
import com.nmp90.mysimplediary.applock.impl.domain.LockChoice
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Notice
import com.nmp90.mysimplediary.navigation.Notices
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry.Action
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.flowOf

@ContributesTo(AppScope::class) @BindingContainer
object LockModule {
    /** Switched on only by someone who can open it. */
    @Provides @IntoSet fun lock(choice: LockChoice, guard: Guard, notices: Notices): SettingsEntry = SettingsEntry("lock", SettingsGroup.Privacy, 1, SettingsEntry.Icon.Lock, Words.Res(R.string.lock_title), flowOf(Words.Res(R.string.lock_detail)),
        Action.Switch(choice.on) { on -> if (!on) choice.set(false) else if (!guard.prove()) notices.show(Notice(Words.Res(R.string.lock_no_phone_lock))) })
    @Provides @IntoSet fun hidden(choice: LockChoice): SettingsEntry = SettingsEntry("hidden", SettingsGroup.Privacy, 2, SettingsEntry.Icon.Hidden, Words.Res(R.string.lock_hide), flowOf(Words.Res(if (Build.VERSION.SDK_INT >= 33) R.string.lock_hide_detail else R.string.lock_hide_detail_old)), Action.Switch(choice.hidden, choice::hide))
}
