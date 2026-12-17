package com.nmp90.mysimplediary.insights.impl.data

import com.nmp90.mysimplediary.insights.impl.domain.Hidden
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Inject @ContributesBinding(AppScope::class)
class StoredHidden(private val preferences: Preferences) : Hidden {
    override val ids: Flow<Set<String>> = preferences.watch(IDS)
    override suspend fun hide(id: String) = withContext(NonCancellable) { preferences.set(IDS, ids.first() + id) }
    override suspend fun show(id: String) = withContext(NonCancellable) { preferences.set(IDS, ids.first() - id) }
    private companion object { val IDS = Preference.texts("insights.hidden") }
}
