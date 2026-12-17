package com.nmp90.mysimplediary.insights.impl.di

import com.nmp90.mysimplediary.ask.api.ui.LookBackKey
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.insights.api.ui.FindingDaysKey
import com.nmp90.mysimplediary.insights.api.ui.FindingsKey
import com.nmp90.mysimplediary.insights.api.ui.InsightsKey
import com.nmp90.mysimplediary.insights.impl.R
import com.nmp90.mysimplediary.insights.impl.ui.FindingDaysRoute
import com.nmp90.mysimplediary.insights.impl.ui.FindingsRoute
import com.nmp90.mysimplediary.insights.impl.ui.InsightsRoute
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Notices
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.Tab
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.ui.DiaryIcons
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object InsightsModule {
    @Provides @IntoSet fun tab(): Tab = Tab(InsightsKey, 2, Words.Res(R.string.insights_title), DiaryIcons.Insights)
    @Provides @IntoSet fun insights(navigator: () -> Navigator): Screen<*> = screen<InsightsKey> { InsightsRoute({ navigator().goTo(FindingsKey) }, { navigator().goTo(LookBackKey) }, { navigator().goTo(PlusKey(PlusKey.Wanted.Insights)) }) }
    @Provides @IntoSet fun findings(navigator: () -> Navigator, notices: Notices): Screen<*> = screen<FindingsKey> { FindingsRoute(notices, { navigator().back() }, { navigator().goTo(FindingDaysKey(it)) }) }
    @Provides @IntoSet fun days(navigator: () -> Navigator): Screen<*> = screen<FindingDaysKey> { FindingDaysRoute(it, { navigator().back() }, { id -> navigator().goTo(EditorKey(id)) }) }
}
