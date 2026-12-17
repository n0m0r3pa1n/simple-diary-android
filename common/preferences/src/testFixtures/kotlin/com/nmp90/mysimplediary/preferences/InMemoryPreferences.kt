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
    override suspend fun all(): Map<String, String> = all.value.mapNotNull { (k, v) -> Written.write(v)?.let { k to it } }.toMap()
    override suspend fun fill(saved: Map<String, String>): Unit = all.update { now -> saved.mapNotNull { (k, v) -> Written.read(v)?.let { k to it } }.toMap() + now }
}
