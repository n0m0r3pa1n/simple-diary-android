package com.nmp90.mysimplediary.search.impl.data

import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import com.nmp90.mysimplediary.search.impl.domain.Recent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Inject @ContributesBinding(AppScope::class)
class StoredRecent(private val preferences: Preferences) : Recent {
    override val words: Flow<List<String>> = preferences.watch(WORDS).map { it.split('\n').filter(String::isNotBlank) }
    override suspend fun add(words: String) = withContext(NonCancellable) {
        val one = words.replace('\n', ' ').trim(); if (one.isNotEmpty()) preferences.set(WORDS, (listOf(one) + this@StoredRecent.words.first().filterNot { it.equals(one, ignoreCase = true) }).take(Recent.MOST).joinToString("\n"))
    }
    override suspend fun forget() = withContext(NonCancellable) { preferences.set(WORDS, "") }
    private companion object { val WORDS = Preference.text("search.recent", "") }
}
