package com.nmp90.mysimplediary.photos.impl.di

import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.photos.api.ui.AddPhotoKey
import com.nmp90.mysimplediary.photos.impl.ui.AddPhotoRoute
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object PhotosModule { @Provides @IntoSet fun add(navigator: () -> Navigator): Screen<*> = screen<AddPhotoKey>(sheet = true) { AddPhotoRoute(it, { navigator().back() }) } }
