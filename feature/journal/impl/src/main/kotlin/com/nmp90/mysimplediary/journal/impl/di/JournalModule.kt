package com.nmp90.mysimplediary.journal.impl.di

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.calendar.api.ui.DayKey
import com.nmp90.mysimplediary.backup.api.ui.RestoreKey
import com.nmp90.mysimplediary.dictation.api.ui.DictateKey
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.journal.api.ui.JournalKey
import com.nmp90.mysimplediary.journal.impl.R
import com.nmp90.mysimplediary.journal.impl.ui.JournalRoute
import com.nmp90.mysimplediary.journal.impl.ui.JournalWays
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.Tab
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.search.api.ui.SearchKey
import com.nmp90.mysimplediary.search.api.ui.TagKey
import com.nmp90.mysimplediary.tracking.api.ui.TrackKey
import com.nmp90.mysimplediary.tracking.api.ui.TrackersKey
import com.nmp90.mysimplediary.ui.DiaryIcons
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object JournalModule {
    @Provides @IntoSet fun tab(): Tab = Tab(JournalKey, 0, Words.Res(R.string.journal_tab), DiaryIcons.Journal)
    @Provides @IntoSet fun journal(navigator: () -> Navigator): Screen<*> = screen<JournalKey> {
        fun go(key: androidx.navigation3.runtime.NavKey) = navigator().goTo(key)
        JournalRoute(JournalWays({ go(EditorKey()) }, { go(EditorKey(it)) }, { go(TrackKey(it)) }, { go(TrackersKey) }, { go(DayKey(it)) }, { go(TagKey(it)) }, { go(SearchKey) }, { go(RestoreKey) }, { go(DictateKey()) }))
    }
}
