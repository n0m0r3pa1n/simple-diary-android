package com.nmp90.mysimplediary.plus.impl.di

import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.plus.impl.ui.PlusSheet
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object PlusModule { @Provides @IntoSet fun plus(navigator: () -> Navigator): Screen<*> = screen<PlusKey>(sheet = true) { PlusSheet(it.wanted) { navigator().back() } } }
