package com.nmp90.mysimplediary.ask.impl.di

import com.nmp90.mysimplediary.ai.api.ui.AiKey
import com.nmp90.mysimplediary.ask.api.ui.AskKey
import com.nmp90.mysimplediary.ask.api.ui.LookBackKey
import com.nmp90.mysimplediary.ask.impl.ui.AskRoute
import com.nmp90.mysimplediary.ask.impl.ui.LookBackRoute
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object AskModule {
    @Provides @IntoSet fun ask(navigator: () -> Navigator): Screen<*> = screen<AskKey> { key -> AskRoute(key, { navigator().back() }, { navigator().goTo(EditorKey(it)) }, { navigator().goTo(AiKey) }) }
    @Provides @IntoSet fun lookBack(navigator: () -> Navigator): Screen<*> = screen<LookBackKey> { LookBackRoute({ navigator().back() }, { navigator().goTo(EditorKey(it)) }, { navigator().goTo(AskKey()) }) }
}
