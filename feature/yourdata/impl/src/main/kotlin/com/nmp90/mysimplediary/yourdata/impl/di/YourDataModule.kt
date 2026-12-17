package com.nmp90.mysimplediary.yourdata.impl.di

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import com.nmp90.mysimplediary.yourdata.api.ui.DeletedKey
import com.nmp90.mysimplediary.yourdata.impl.R
import com.nmp90.mysimplediary.yourdata.impl.ui.DeletedRoute
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.flowOf

@ContributesTo(AppScope::class) @BindingContainer
object YourDataModule {
    @Provides @IntoSet fun deleted(navigator: () -> Navigator): Screen<*> = screen<DeletedKey> { DeletedRoute({ navigator().back() }) }
    @Provides @IntoSet fun setting(): SettingsEntry = SettingsEntry("deleted", SettingsGroup.YourData, 3, SettingsEntry.Icon.Deleted, Words.Res(R.string.deleted_title), flowOf(null), SettingsEntry.Action.Open(DeletedKey))
}
