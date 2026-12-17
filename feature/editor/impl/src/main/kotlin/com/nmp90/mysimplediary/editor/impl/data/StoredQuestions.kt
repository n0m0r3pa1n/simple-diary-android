package com.nmp90.mysimplediary.editor.impl.data

import com.nmp90.mysimplediary.editor.impl.domain.Questions
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

@Inject @ContributesBinding(AppScope::class)
class StoredQuestions(private val preferences: Preferences) : Questions {
    override val on: Flow<Boolean> = preferences.watch(ON)
    override suspend fun set(on: Boolean) = withContext(NonCancellable) { preferences.set(ON, on) }
    override val questions: Flow<List<String>> = preferences.watch(QUESTIONS).map(::read)
    override val templates: Flow<List<String>> = preferences.watch(TEMPLATES).map(::read)
    override suspend fun setQuestions(all: List<String>) = withContext(NonCancellable) { preferences.set(QUESTIONS, Json.encodeToString(TEXTS, all)) }
    override suspend fun setTemplates(all: List<String>) = withContext(NonCancellable) { preferences.set(TEMPLATES, Json.encodeToString(TEXTS, all)) }
    private fun read(saved: String): List<String> = runCatching { Json.decodeFromString(TEXTS, saved) }.getOrDefault(emptyList())
    private companion object { val TEXTS = ListSerializer(String.serializer()); val ON = Preference.switch("editor.question", true); val QUESTIONS = Preference.text("editor.questions", "[]"); val TEMPLATES = Preference.text("editor.templates", "[]") }
}
