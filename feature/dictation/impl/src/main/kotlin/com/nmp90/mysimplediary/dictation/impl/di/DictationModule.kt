package com.nmp90.mysimplediary.dictation.impl.di

import com.nmp90.mysimplediary.dictation.api.ui.DictateKey
import com.nmp90.mysimplediary.dictation.impl.ui.DictateRoute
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
object DictationModule {
    /** From the editor one comes back to it. From elsewhere the new entry is opened, to be read and mended. */
    @Provides @IntoSet fun dictate(navigator: () -> Navigator): Screen<*> = screen<DictateKey> { key -> DictateRoute(key, { note -> navigator().run { back(); if (key.note == null && note != null) goTo(EditorKey(note)) } }) }
}
