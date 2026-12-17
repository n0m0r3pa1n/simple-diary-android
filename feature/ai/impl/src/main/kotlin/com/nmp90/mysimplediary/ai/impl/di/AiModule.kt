package com.nmp90.mysimplediary.ai.impl.di

import android.content.Context
import com.nmp90.mysimplediary.ai.api.domain.Meaning
import com.nmp90.mysimplediary.ai.api.domain.Teller
import com.nmp90.mysimplediary.ai.api.ui.AiKey
import com.nmp90.mysimplediary.ai.impl.R
import com.nmp90.mysimplediary.ai.impl.data.InSight
import com.nmp90.mysimplediary.ai.impl.ui.AiRoute
import com.nmp90.mysimplediary.ask.api.ui.AskKey
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.ondeviceai.Shelf
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import java.io.File

@ContributesTo(AppScope::class) @BindingContainer
object AiModule {
    @Provides @SingleIn(AppScope::class) fun sight(scope: CoroutineScope): InSight = InSight.ofThisApp(scope)
    @Provides @SingleIn(AppScope::class) fun shelf(context: Context): Shelf = Shelf(File(context.noBackupFilesDir, "models"))
    @Provides @IntoSet fun ai(navigator: () -> Navigator): Screen<*> = screen<AiKey> { AiRoute({ navigator().back() }, { navigator().goTo(PlusKey(PlusKey.Wanted.Answers)) }, { navigator().goTo(AskKey()) }) }
    @Provides @IntoSet fun setting(meaning: Meaning, teller: Teller): SettingsEntry = SettingsEntry("ai", SettingsGroup.YourData, 3, SettingsEntry.Icon.Question, Words.Res(R.string.ai_title),
        combine(meaning.ready, teller.ready) { m, t -> Words.Res(if (m && t) R.string.ai_both else if (m) R.string.ai_meaning_on else if (t) R.string.ai_answers_on else R.string.ai_off) }, SettingsEntry.Action.Open(AiKey))
}
