package com.nmp90.mysimplediary.notes.impl.data

import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.database.DiaryFile
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening.State
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class)
class StoredOpening(private val db: DiaryDatabase, private val file: DiaryFile, private val dispatchers: DiaryDispatchers) : DiaryOpening {
    private val one = Mutex()
    override val state = MutableStateFlow<State>(State.Opening)

    override suspend fun open() = one.withLock {
        if (state.value == State.Ready) return@withLock
        state.value = State.Opening
        // Any question makes Room open the file and change the old tables.
        state.value = try { withContext(dispatchers.io) { db.notes().rows() }; State.Ready } catch (e: CancellationException) { throw e } catch (e: Exception) { State.Failed(reason(e)) }
    }

    override suspend fun oldNotes(): Outcome<String> = withContext(dispatchers.io) { try { Outcome.Done(file.oldNotesAsText()) } catch (e: CancellationException) { throw e } catch (e: Exception) { Outcome.Failed(reason(e)) } }

    private fun reason(e: Throwable): Outcome.Reason {
        val said = generateSequence(e) { it.cause }.joinToString(" ") { it.message.orEmpty() }
        val full = file.file.parentFile?.usableSpace.let { it != null && it in 1..<ROOM } || listOf("ENOSPC", "No space left", "disk is full").any { it in said }
        return if (full) Outcome.Reason.NoSpace else Outcome.Reason.Damaged
    }

    private companion object { const val ROOM = 5L * 1024 * 1024 }
}
