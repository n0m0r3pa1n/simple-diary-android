package com.nmp90.mysimplediary.dictation.impl.data

import com.nmp90.mysimplediary.dictation.impl.domain.DictationChoice
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Inject @ContributesBinding(AppScope::class)
class StoredDictation(private val preferences: Preferences) : DictationChoice {
    override val agreed: Flow<Boolean> = preferences.watch(AGREED)
    override val language: Flow<String?> = preferences.watch(LANGUAGE).map { it.ifEmpty { null } }
    override suspend fun agree() = withContext(NonCancellable) { preferences.set(AGREED, true) }
    override suspend fun speak(language: String) = withContext(NonCancellable) { preferences.set(LANGUAGE, language) }
    // "voice." stays on this phone: each phone asks for itself before anything is sent from it.
    private companion object { val AGREED = Preference.switch("voice.agreed", false); val LANGUAGE = Preference.text("voice.language", "") }
}
