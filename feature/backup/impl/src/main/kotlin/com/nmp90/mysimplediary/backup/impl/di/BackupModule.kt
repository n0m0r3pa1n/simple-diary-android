package com.nmp90.mysimplediary.backup.impl.di

import com.nmp90.mysimplediary.backup.api.ui.BackupKey
import com.nmp90.mysimplediary.backup.api.ui.RestoreKey
import com.nmp90.mysimplediary.backup.impl.R
import com.nmp90.mysimplediary.backup.impl.domain.Backup
import com.nmp90.mysimplediary.backup.impl.ui.BackupRoute
import com.nmp90.mysimplediary.backup.impl.ui.RestoreRoute
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.map

@ContributesTo(AppScope::class) @BindingContainer
object BackupModule {
    @Provides @IntoSet fun backup(navigator: () -> Navigator): Screen<*> = screen<BackupKey> { BackupRoute({ navigator().back() }, { navigator().goTo(RestoreKey) }, { navigator().goTo(PlusKey(PlusKey.Wanted.Backup)) }) }
    @Provides @IntoSet fun restore(navigator: () -> Navigator): Screen<*> = screen<RestoreKey> { RestoreRoute({ navigator().back() }, { navigator().back() }) }
    @Provides @IntoSet fun setting(backup: Backup, plus: Plus): SettingsEntry = SettingsEntry("backup", SettingsGroup.YourData, 2, SettingsEntry.Icon.Cloud, Words.Res(R.string.backup_title),
        backup.state.map { Words.Res(if (!it.on) R.string.backup_off else if (it.problem != null) R.string.backup_look else R.string.backup_on) }, SettingsEntry.Action.Open(BackupKey), badge = plus.active.map { if (it) null else Words.Res(R.string.backup_plus) })
}
