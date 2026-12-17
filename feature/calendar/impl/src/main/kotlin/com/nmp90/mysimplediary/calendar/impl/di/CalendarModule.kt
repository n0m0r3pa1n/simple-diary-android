package com.nmp90.mysimplediary.calendar.impl.di

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.calendar.api.ui.CalendarKey
import com.nmp90.mysimplediary.calendar.api.ui.DayKey
import com.nmp90.mysimplediary.calendar.api.ui.OnThisDayKey
import com.nmp90.mysimplediary.calendar.impl.ui.OnThisDayRoute
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.calendar.impl.R
import com.nmp90.mysimplediary.calendar.impl.ui.CalendarRoute
import com.nmp90.mysimplediary.calendar.impl.ui.DayRoute
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.Tab
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.search.api.ui.SearchKey
import com.nmp90.mysimplediary.search.api.ui.TagKey
import com.nmp90.mysimplediary.ui.DiaryIcons
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object CalendarModule {
    @Provides @IntoSet fun tab(): Tab = Tab(CalendarKey, 1, Words.Res(R.string.calendar_title), DiaryIcons.Calendar)
    @Provides @IntoSet fun calendar(navigator: () -> Navigator): Screen<*> = screen<CalendarKey> { CalendarRoute({ navigator().goTo(DayKey(it)) }, { navigator().goTo(EditorKey(it)) }, { navigator().goTo(TagKey(it)) }, { navigator().goTo(EditorKey(day = it)) }, { navigator().goTo(SearchKey) }, { has -> navigator().goTo(if (has) OnThisDayKey else PlusKey(PlusKey.Wanted.OnThisDay)) }) }
    @Provides @IntoSet fun memories(navigator: () -> Navigator): Screen<*> = screen<OnThisDayKey> { OnThisDayRoute({ navigator().back() }, { id -> navigator().goTo(EditorKey(id)) }, { t -> navigator().goTo(TagKey(t)) }) }
    @Provides @IntoSet fun day(navigator: () -> Navigator): Screen<*> = screen<DayKey> { DayRoute(it, { navigator().back() }, { id -> navigator().goTo(EditorKey(id)) }, { t -> navigator().goTo(TagKey(t)) }, { d -> navigator().goTo(EditorKey(day = d)) }) }
}
