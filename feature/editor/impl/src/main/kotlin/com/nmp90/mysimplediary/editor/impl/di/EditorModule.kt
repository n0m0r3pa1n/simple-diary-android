package com.nmp90.mysimplediary.editor.impl.di

import com.nmp90.mysimplediary.appearance.api.ui.BackgroundKey
import com.nmp90.mysimplediary.appearance.api.ui.FontKey
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.editor.api.ui.VersionsKey
import com.nmp90.mysimplediary.editor.impl.R
import com.nmp90.mysimplediary.editor.impl.domain.Questions
import com.nmp90.mysimplediary.editor.impl.ui.EditorRoute
import com.nmp90.mysimplediary.editor.impl.ui.VersionsRoute
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Notices
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.photos.api.ui.AddPhotoKey
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.flowOf

@ContributesTo(AppScope::class) @BindingContainer
object EditorModule {
    @Provides @IntoSet fun editor(navigator: () -> Navigator, notices: Notices): Screen<*> = screen<EditorKey> { key ->
        EditorRoute(key, notices, { navigator().back() }, { navigator().goTo(BackgroundKey(it)) }, { navigator().goTo(FontKey(it)) }, { navigator().goTo(AddPhotoKey(it)) }, { navigator().goTo(PlusKey(PlusKey.Wanted.Photos)) }, { navigator().goTo(VersionsKey(it)) })
    }
    @Provides @IntoSet fun versions(navigator: () -> Navigator): Screen<*> = screen<VersionsKey> { VersionsRoute(it, { navigator().back() }) }
    @Provides @IntoSet fun question(questions: Questions): SettingsEntry = SettingsEntry("question", SettingsGroup.YourDay, 3, SettingsEntry.Icon.Question, Words.Res(R.string.editor_question_setting), flowOf(null), SettingsEntry.Action.Switch(questions.on, questions::set))
}
