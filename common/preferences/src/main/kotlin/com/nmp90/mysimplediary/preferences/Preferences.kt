package com.nmp90.mysimplediary.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File
import androidx.datastore.preferences.core.Preferences as Stored

/** Small settings that survive a restart. Each feature keeps its own [Preference]s. */
interface Preferences {
    fun <T : Any> watch(preference: Preference<T>): Flow<T>
    suspend fun <T : Any> set(preference: Preference<T>, value: T)

    /** Everything that was ever chosen, written as text, for a backup. */
    suspend fun all(): Map<String, String>
    /** Puts back what [all] gave, but only where nothing has been chosen here yet. */
    suspend fun fill(saved: Map<String, String>)
}

/** The first letter says what kind of value it is. */
internal object Written {
    private const val BETWEEN = "\u001F"
    fun write(value: Any?): String? = when (value) { is Boolean -> "b$value"; is Int -> "n$value"; is String -> "t$value"; is Set<*> -> "s" + value.joinToString(BETWEEN); else -> null }
    fun read(text: String): Any? { val v = text.drop(1); return when (text.firstOrNull()) { 'b' -> v.toBooleanStrictOrNull(); 'n' -> v.toIntOrNull(); 't' -> v; 's' -> if (v.isEmpty()) emptySet<String>() else v.split(BETWEEN).toSet(); else -> null } }
}

/** A setting with a name, a value to start from and a way to be written down. A value nobody knows any more reads as [default]. */
class Preference<T : Any> private constructor(val name: String, val default: T, internal val kind: Kind, internal val write: (T) -> Any, internal val read: (Any) -> T?) {
    internal enum class Kind { Text, Number, Switch, Texts }

    @Suppress("UNCHECKED_CAST")
    companion object {
        fun switch(name: String, default: Boolean): Preference<Boolean> = Preference(name, default, Kind.Switch, { it }, { it as? Boolean })
        fun number(name: String, default: Int): Preference<Int> = Preference(name, default, Kind.Number, { it }, { it as? Int })
        fun text(name: String, default: String): Preference<String> = Preference(name, default, Kind.Text, { it }, { it as? String })
        fun texts(name: String, default: Set<String> = emptySet()): Preference<Set<String>> = Preference(name, default, Kind.Texts, { it }, { it as? Set<String> })

        /** One of several values, written with [id] so that renaming it in code changes nothing on the phone. */
        fun <T : Any> choice(name: String, default: T, all: List<T>, id: (T) -> String): Preference<T> = Preference(name, default, Kind.Text, id, { saved -> all.firstOrNull { id(it) == saved } })
    }
}

class StoredPreferences(file: File, scope: CoroutineScope) : Preferences {
    // A damaged file must not keep the diary closed; the settings start over and the entries are elsewhere.
    private val store: DataStore<Stored> = PreferenceDataStoreFactory.create(ReplaceFileCorruptionHandler { emptyPreferences() }, scope = scope) { file }

    override fun <T : Any> watch(preference: Preference<T>): Flow<T> = store.data.map { all -> all.asMap().entries.firstOrNull { it.key.name == preference.name }?.value?.let(preference.read) ?: preference.default }.distinctUntilChanged()

    override suspend fun all(): Map<String, String> = store.data.first().asMap().entries.mapNotNull { (k, v) -> Written.write(v)?.let { k.name to it } }.toMap()
    @Suppress("UNCHECKED_CAST")
    override suspend fun fill(saved: Map<String, String>) { store.edit { all ->
        val chosen = all.asMap().keys.mapTo(HashSet()) { it.name }
        for ((name, text) in saved) if (name !in chosen) when (val v = Written.read(text)) { is Boolean -> all[booleanPreferencesKey(name)] = v; is Int -> all[intPreferencesKey(name)] = v; is String -> all[stringPreferencesKey(name)] = v; is Set<*> -> all[stringSetPreferencesKey(name)] = v as Set<String> }
    } }

    @Suppress("UNCHECKED_CAST")
    override suspend fun <T : Any> set(preference: Preference<T>, value: T) {
        val v = preference.write(value)
        store.edit { when (preference.kind) {
            Preference.Kind.Text -> it[stringPreferencesKey(preference.name)] = v as String
            Preference.Kind.Number -> it[intPreferencesKey(preference.name)] = v as Int
            Preference.Kind.Switch -> it[booleanPreferencesKey(preference.name)] = v as Boolean
            Preference.Kind.Texts -> it[stringSetPreferencesKey(preference.name)] = v as Set<String>
        } }
    }
}
