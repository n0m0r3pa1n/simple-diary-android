package com.nmp90.mysimplediary.preferences

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class InMemoryPreferences : Preferences {
    private val all = MutableStateFlow(emptyMap<String, Any>())
    // Written and read the same way as on the phone, so that a test sees the same values.
    override fun <T : Any> watch(preference: Preference<T>): Flow<T> = all.map { it[preference.name]?.let(preference.read) ?: preference.default }.distinctUntilChanged()
    override suspend fun <T : Any> set(preference: Preference<T>, value: T): Unit = all.update { it + (preference.name to preference.write(value)) }
}
