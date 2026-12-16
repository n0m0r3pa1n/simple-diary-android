package com.nmp90.mysimplediary.tracking.impl.di

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.tracking.api.ui.OwnTrackerKey
import com.nmp90.mysimplediary.tracking.api.ui.TrackKey
import com.nmp90.mysimplediary.tracking.api.ui.TrackersKey
import com.nmp90.mysimplediary.tracking.impl.R
import com.nmp90.mysimplediary.tracking.impl.ui.OwnTrackerRoute
import com.nmp90.mysimplediary.tracking.impl.ui.TrackRoute
import com.nmp90.mysimplediary.tracking.impl.ui.TrackersRoute
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.map

@ContributesTo(AppScope::class) @BindingContainer
object TrackingModule {
    @Provides @IntoSet fun track(navigator: () -> Navigator): Screen<*> = screen<TrackKey>(sheet = true) { TrackRoute(it, { navigator().back() }) }
    @Provides @IntoSet fun trackers(navigator: () -> Navigator): Screen<*> = screen<TrackersKey> { TrackersRoute({ navigator().back() }, { navigator().goTo(OwnTrackerKey(it)) }) }
    @Provides @IntoSet fun own(navigator: () -> Navigator): Screen<*> = screen<OwnTrackerKey> { OwnTrackerRoute(it, { navigator().back() }, { navigator().back() }) }
    @Provides @IntoSet fun setting(trackers: Trackers): SettingsEntry = SettingsEntry("trackers", SettingsGroup.YourDay, 1, SettingsEntry.Icon.Smile, Words.Res(R.string.track_title), trackers.mine.map { m -> Words.Together(m.map { it.name }).takeIf { m.isNotEmpty() } }, SettingsEntry.Action.Open(TrackersKey))
}
