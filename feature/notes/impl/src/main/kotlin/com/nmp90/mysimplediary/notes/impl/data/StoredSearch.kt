package com.nmp90.mysimplediary.notes.impl.data

import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.DayFact
import com.nmp90.mysimplediary.notes.api.domain.DayFacts
import com.nmp90.mysimplediary.notes.api.domain.NotesSearch
import com.nmp90.mysimplediary.notes.api.domain.Memories
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.PhotosInUse
import com.nmp90.mysimplediary.notes.api.domain.photoOfBackground
import com.nmp90.mysimplediary.notes.api.domain.SearchHit
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.notes.api.domain.WholeDiary
import com.nmp90.mysimplediary.notes.impl.domain.Finding
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

@Inject @ContributesBinding(AppScope::class)
class StoredSearch(db: DiaryDatabase) : NotesSearch {
    private val notes = db.notes()

    override fun search(query: SearchQuery): Flow<List<SearchHit>> {
        val finding = Finding(query.words)
        // "!?" is not empty, but there is no word in it to look for.
        if (query.isEmpty || (finding.nothing && query.words.isNotBlank())) return flowOf(emptyList())
        return notes.search(finding.match, query.tags.toList(), query.tags.size, query.tracker, query.levels.isEmpty(), query.levels.toList(), query.withPhotos, query.from?.toString() ?: FIRST_DAY, query.to?.toString() ?: LAST_DAY, NotesSearch.LIMIT)
            .map { all -> all.map { n -> val note = n.toNote(); val title = Markdown.title(note.text); val snippet = finding.snippet(note.text); SearchHit(note, title, title?.let(finding::marks).orEmpty(), snippet, finding.marks(snippet)) } }.distinctUntilChanged()
    }
}

@Inject @ContributesBinding(AppScope::class)
class StoredDayFacts(db: DiaryDatabase) : DayFacts {
    private val notes = db.notes()
    override fun between(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, DayFact>> = combine(notes.counts(from.toString(), to.toString()), notes.levels(from.toString(), to.toString())) { counts, levels ->
        val byDay = levels.groupBy { it.day }
        counts.associate { c -> LocalDate.parse(c.day) to DayFact(c.notes, byDay[c.day].orEmpty().associate { it.trackerId to it.average }) }
    }.distinctUntilChanged()
}

@Inject @ContributesBinding(AppScope::class)
class StoredPhotosInUse(private val db: DiaryDatabase) : PhotosInUse {
    override suspend fun ids(): Set<String> = db.notes().withPhotos().flatMap { it.lineSequence().mapNotNull { line -> Markdown.photo(line)?.first } }.toSet() + db.notes().photoBackgrounds().mapNotNull(::photoOfBackground)
}

@Inject @ContributesBinding(AppScope::class)
class StoredWholeDiary(private val db: DiaryDatabase) : WholeDiary {
    override suspend fun entries(): List<Note> = db.notes().everything().map { it.toNote() }
    override val all: Flow<List<Note>> = db.notes().watchEverything().distinctUntilChanged().map { l -> l.map { it.toNote() } }
    override val size: Flow<Int> = db.notes().count(null, FIRST_DAY, LAST_DAY).distinctUntilChanged()
}

@Inject @ContributesBinding(AppScope::class)
class StoredMemories(private val db: DiaryDatabase) : Memories {
    override fun of(day: LocalDate): Flow<List<Note>> {
        val date = "$day".substring(5); val short = date == "02-28" && runCatching { LocalDate(day.year, 2, 29) }.isFailure
        return db.notes().onDates(listOfNotNull(date, if (short) "02-29" else null), "${day.year}").map { l -> l.map { it.toNote() } }.distinctUntilChanged()
    }
    override val first: Flow<LocalDate?> = db.notes().firstDay().map { it?.let(LocalDate::parse) }.distinctUntilChanged()
}
