package com.nmp90.mysimplediary.notes.api.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Every part that is given must match. */
public data class SearchQuery(val words: String = "", val tags: Set<String> = emptySet(), val tracker: String? = null, val levels: Set<Int> = emptySet(), val withPhotos: Boolean = false, val from: LocalDate? = null, val to: LocalDate? = null) {
    public val isEmpty: Boolean get() = words.isBlank() && tags.isEmpty() && tracker == null && levels.isEmpty() && !withPhotos && from == null && to == null
}

/** A found entry: its title, a piece of plain text around the first found word, and where in the two the words are. */
public data class SearchHit(val note: Note, val title: String?, val titleMarks: List<IntRange>, val snippet: String, val marks: List<IntRange>)

public interface NotesSearch {
    /** Newest first, at most [LIMIT]. A word is found by its beginning, whatever the case. An empty query finds nothing. */
    public fun search(query: SearchQuery): Flow<List<SearchHit>>

    public companion object { public const val LIMIT: Int = 200 }
}
