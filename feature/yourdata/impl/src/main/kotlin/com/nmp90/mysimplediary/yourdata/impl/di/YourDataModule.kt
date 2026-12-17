package com.nmp90.mysimplediary.yourdata.impl.di

import com.nmp90.mysimplediary.backup.api.ui.BackupKey
import com.nmp90.mysimplediary.backup.api.ui.RestoreKey
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import com.nmp90.mysimplediary.yourdata.api.ui.DeletedKey
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.yourdata.api.ui.BookKey
import com.nmp90.mysimplediary.yourdata.api.ui.PrivacyKey
import com.nmp90.mysimplediary.yourdata.api.ui.YourDataKey
import com.nmp90.mysimplediary.yourdata.impl.R
import com.nmp90.mysimplediary.yourdata.impl.ui.BookRoute
import com.nmp90.mysimplediary.yourdata.impl.ui.DeletedRoute
import com.nmp90.mysimplediary.yourdata.impl.ui.PrivacyScreen
import com.nmp90.mysimplediary.yourdata.impl.ui.YourDataRoute
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.flowOf

@ContributesTo(AppScope::class) @BindingContainer
object YourDataModule {
    @Provides @IntoSet fun deleted(navigator: () -> Navigator): Screen<*> = screen<DeletedKey> { DeletedRoute({ navigator().back() }) }
    @Provides @IntoSet fun privacy(navigator: () -> Navigator): Screen<*> = screen<PrivacyKey> { PrivacyScreen { navigator().back() } }
    @Provides @IntoSet fun about(): SettingsEntry = SettingsEntry("privacy", SettingsGroup.About, 5, SettingsEntry.Icon.Hidden, Words.Res(R.string.privacy_title), flowOf(Words.Res(R.string.privacy_detail)), SettingsEntry.Action.Open(PrivacyKey))
    @Provides @IntoSet fun book(navigator: () -> Navigator): Screen<*> = screen<BookKey> { BookRoute({ navigator().back() }) }
    @Provides @IntoSet fun data(navigator: () -> Navigator, clock: DiaryClock): Screen<*> = screen<YourDataKey> { YourDataRoute(clock::today, { navigator().back() }, { navigator().goTo(DeletedKey) }, { navigator().goTo(BackupKey) }, { navigator().goTo(RestoreKey) }, { has -> navigator().goTo(if (has) BookKey else PlusKey(PlusKey.Wanted.Book)) }) }
    @Provides @IntoSet fun setting(): SettingsEntry = SettingsEntry("data", SettingsGroup.YourData, 1, SettingsEntry.Icon.Data, Words.Res(R.string.data_title), flowOf(Words.Res(R.string.data_detail)), SettingsEntry.Action.Open(YourDataKey))
}
