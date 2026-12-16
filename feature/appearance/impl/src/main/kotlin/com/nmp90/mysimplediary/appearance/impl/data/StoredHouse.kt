package com.nmp90.mysimplediary.appearance.impl.data

import com.nmp90.mysimplediary.appearance.api.domain.House
import com.nmp90.mysimplediary.appearance.api.domain.Letters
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
class StoredHouse(private val preferences: Preferences) : House {
    override val place: Flow<String> = preferences.watch(PLACE)
    override suspend fun move(place: String) = withContext(NonCancellable) { preferences.set(PLACE, place) }
    private companion object { val PLACE = Preference.text("house.place", "hills") }
}

@Inject @ContributesBinding(AppScope::class)
class StoredLetters(private val preferences: Preferences) : Letters {
    override val forNewEntries: Flow<String?> = preferences.watch(FONT).map { it.ifEmpty { null } }
    override val size: Flow<Int> = preferences.watch(SIZE)
    override suspend fun useForNewEntries(font: String?) = withContext(NonCancellable) { preferences.set(FONT, font.orEmpty()) }
    override suspend fun setSize(size: Int) = withContext(NonCancellable) { preferences.set(SIZE, size) }
    private companion object { val FONT = Preference.text("letters.font", ""); val SIZE = Preference.number("letters.size", 17) }
}
