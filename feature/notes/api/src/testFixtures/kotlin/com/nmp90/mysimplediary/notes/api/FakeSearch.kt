package com.nmp90.mysimplediary.notes.api

import com.nmp90.mysimplediary.notes.api.domain.NotesSearch
import com.nmp90.mysimplediary.notes.api.domain.SearchHit
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Looks for the words as they are. The finer rules are tested on the real one. [asked] is what it was asked. */
public class FakeSearch(private val notes: FakeNotes) : NotesSearch {
    public val asked: MutableList<SearchQuery> = ArrayList()
    override fun search(query: SearchQuery): Flow<List<SearchHit>> { asked += query; return notes.all.map { all ->
        all.filter { n -> n.text.contains(query.words, ignoreCase = true) && n.tags.containsAll(query.tags) && (query.tracker == null || n.track?.tracker == query.tracker) && (query.levels.isEmpty() || n.track?.level in query.levels) && (!query.withPhotos || "](photo:" in n.text) && (query.from?.let { n.day >= it } ?: true) && (query.to?.let { n.day <= it } ?: true) }
            .sortedByDescending { it.day }.map { n -> val title = n.text.lineSequence().first().takeIf { it.startsWith("# ") }?.drop(2); val text = if (title == null) n.text else n.text.substringAfter('\n', ""); val at = if (query.words.isBlank()) -1 else text.indexOf(query.words, ignoreCase = true); SearchHit(n, title, emptyList(), text, if (at < 0) emptyList() else listOf(at until at + query.words.length)) }
    } }
}
