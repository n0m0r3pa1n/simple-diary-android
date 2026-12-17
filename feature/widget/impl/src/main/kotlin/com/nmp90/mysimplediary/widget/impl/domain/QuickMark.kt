package com.nmp90.mysimplediary.widget.impl.domain

import com.nmp90.mysimplediary.appearance.api.domain.Appearance
import com.nmp90.mysimplediary.appearance.api.domain.Letters
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.applock.api.domain.AppLock
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.minutes

/** What the widget shows. [tracker] is null when nothing is followed, and [level] is today's last face, which a locked diary keeps to itself. */
data class Asked(val tracker: Tracker?, val level: Int?, val look: Look)

/** A face pressed outside the app. */
@Inject class QuickMark(private val notes: NotesRepository, private val trackers: Trackers, private val letters: Letters, appearance: Appearance, lock: AppLock, private val clock: DiaryClock) {
    private val about: Flow<Tracker?> = trackers.mine.map { m -> m.firstOrNull { it.id == Trackers.FEELING } ?: m.firstOrNull() }

    @OptIn(ExperimentalCoroutinesApi::class)
    val asked: Flow<Asked> = clock.days().flatMapLatest { today -> combine(about, notes.ofDay(today), appearance.look, lock.on) { t, entries, look, locked -> Asked(t, if (locked) null else entries.firstOrNull { it.track != null && it.track?.tracker == t?.id }?.track?.level, look) } }.distinctUntilChanged()

    /** Another face soon after the first is a correction and not a second entry. */
    suspend fun mark(level: Int) {
        val t = about.first() ?: return; val last = notes.ofDay(clock.today()).first().firstOrNull { it.track?.tracker == t.id }
        val same = last?.takeIf { it.text.isBlank() && clock.now() - it.changed in kotlin.time.Duration.ZERO..SOON }
        notes.save(NoteDraft(same?.id, tags = same?.tags.orEmpty(), track = Track(t.id, level), font = letters.forNewEntries.first()))
    }
    private companion object { val SOON = 10.minutes }
}
