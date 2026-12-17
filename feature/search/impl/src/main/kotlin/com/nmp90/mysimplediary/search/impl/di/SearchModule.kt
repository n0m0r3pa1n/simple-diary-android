package com.nmp90.mysimplediary.search.impl.di

import com.nmp90.mysimplediary.ask.api.ui.AskKey
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.search.api.ui.SearchKey
import com.nmp90.mysimplediary.search.api.ui.TagKey
import com.nmp90.mysimplediary.search.impl.ui.SearchRoute
import com.nmp90.mysimplediary.search.impl.ui.TagRoute
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object SearchModule {
    @Provides @IntoSet fun search(navigator: () -> Navigator, clock: DiaryClock): Screen<*> = screen<SearchKey> { SearchRoute(clock::today, { navigator().back() }, { navigator().goTo(EditorKey(it)) }, { navigator().goTo(TagKey(it)) }, { navigator().goTo(AskKey(it)) }) }
    @Provides @IntoSet fun tag(navigator: () -> Navigator): Screen<*> = screen<TagKey> { key -> TagRoute(key, { navigator().back() }, { navigator().goTo(EditorKey(it)) }, { navigator().goTo(TagKey(it)) }, { navigator().goTo(EditorKey(tag = key.tag)) }) }
}
