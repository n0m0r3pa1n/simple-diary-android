package com.nmp90.mysimplediary.notes.impl.di

import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.notes.api.ui.RescueKey
import com.nmp90.mysimplediary.notes.impl.ui.RescueRoute
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object NotesModule { @Provides @IntoSet fun rescue(): Screen<*> = screen<RescueKey> { RescueRoute() } }
