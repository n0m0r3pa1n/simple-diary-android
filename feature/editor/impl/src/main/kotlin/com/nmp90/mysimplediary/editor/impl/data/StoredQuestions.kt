package com.nmp90.mysimplediary.editor.impl.data

import com.nmp90.mysimplediary.editor.impl.domain.Questions
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

@Inject @ContributesBinding(AppScope::class)
class StoredQuestions(private val preferences: Preferences) : Questions {
    override val on: Flow<Boolean> = preferences.watch(ON)
    override suspend fun set(on: Boolean) = withContext(NonCancellable) { preferences.set(ON, on) }
    private companion object { val ON = Preference.switch("editor.question", true) }
}
