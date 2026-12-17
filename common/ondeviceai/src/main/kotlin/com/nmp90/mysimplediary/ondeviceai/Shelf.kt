package com.nmp90.mysimplediary.ondeviceai

import com.nmp90.mysimplediary.base.Outcome
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/** A model: one large file that has to be brought to the phone once. The [url] names an exact version, and [sha256] says that nothing else has come. */
data class Weights(val name: String, val url: String, val bytes: Long, val sha256: String)

sealed interface OnShelf {
    /** [here] bytes of it have come before and will not be brought again. */
    data class Missing(val here: Long = 0) : OnShelf
    data class Coming(val here: Long) : OnShelf
    data object Checking : OnShelf
    data object Ready : OnShelf
}

/** Where the models stand. The folder is one that no backup takes. Who calls [bring] looks after the kind of network. */
class Shelf(private val folder: File, private val io: CoroutineDispatcher = Dispatchers.IO, private val room: (File) -> Long = File::getUsableSpace) {
    private val states = HashMap<String, MutableStateFlow<OnShelf>>(); private val one = Mutex()

    fun file(w: Weights) = File(folder, w.name)
    private fun part(w: Weights) = File(folder, "${w.name}.part")
    private fun look(w: Weights): OnShelf = if (file(w).length() == w.bytes) OnShelf.Ready else OnShelf.Missing(part(w).length())
    private fun held(w: Weights) = synchronized(states) { states.getOrPut(w.name) { MutableStateFlow(look(w)) } }
    fun state(w: Weights): StateFlow<OnShelf> = held(w).asStateFlow()

    /** Goes on from where it stopped. What has come stays when the connection is lost or the work is stopped. */
    suspend fun bring(w: Weights): Outcome<Unit> = one.withLock { withContext(io) {
        val state = held(w); if (look(w) == OnShelf.Ready) { state.value = OnShelf.Ready; return@withContext Outcome.Done(Unit) }
        try {
            folder.mkdirs(); if (part(w).length() > w.bytes) part(w).delete()
            if (room(folder) < w.bytes - part(w).length() + SPARE) return@withContext Outcome.Failed(Outcome.Reason.NoSpace)
            state.value = OnShelf.Coming(part(w).length()); if (part(w).length() < w.bytes) fetch(w, state)?.let { return@withContext Outcome.Failed(it) }
            state.value = OnShelf.Checking; if (part(w).length() != w.bytes || sum(part(w)) != w.sha256) { part(w).delete(); return@withContext Outcome.Failed(Outcome.Reason.Damaged) }
            if (!part(w).renameTo(file(w))) Outcome.Failed(Outcome.Reason.NoSpace) else Outcome.Done(Unit)
        } catch (_: IOException) { Outcome.Failed(if (room(folder) < SPARE / 2) Outcome.Reason.NoSpace else Outcome.Reason.NoConnection) } finally { state.value = look(w) }
    } }

    suspend fun remove(w: Weights) = one.withLock { withContext(io) {
        // The engine keeps what it has worked out beside the model, under names that begin the same way.
        folder.listFiles { _, name -> name.startsWith(w.name) }.orEmpty().forEach { it.deleteRecursively() }; held(w).value = look(w)
    } }

    /** Null when all of it has come. */
    private suspend fun fetch(w: Weights, state: MutableStateFlow<OnShelf>): Outcome.Reason? {
        val before = part(w).length(); val c = URL(w.url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 20_000; c.readTimeout = 60_000; c.setRequestProperty("Accept-Encoding", "identity"); if (before > 0) c.setRequestProperty("Range", "bytes=$before-")
            val code = c.responseCode; if (code == 429 || code >= 500) return Outcome.Reason.NoConnection; if (code != 200 && code != 206) return Outcome.Reason.Damaged
            // A server that does not know how to go on sends everything again.
            var here = if (code == 206) before else 0L; var told = here
            c.inputStream.use { from -> FileOutputStream(part(w), code == 206).use { to ->
                val some = ByteArray(1 shl 16)
                while (true) { coroutineContext.ensureActive(); val n = from.read(some); if (n < 0) break; if (here + n > w.bytes) return Outcome.Reason.Damaged; to.write(some, 0, n); here += n; if (here - told >= w.bytes / 500) { told = here; state.value = OnShelf.Coming(here) } }
                to.fd.sync()
            } }
            return if (here < w.bytes) Outcome.Reason.NoConnection else null
        } finally { c.disconnect() }
    }

    private suspend fun sum(f: File): String { val sha = MessageDigest.getInstance("SHA-256"); val some = ByteArray(1 shl 18); f.inputStream().use { while (true) { coroutineContext.ensureActive(); val n = it.read(some); if (n < 0) break; sha.update(some, 0, n) } }; return sha.digest().joinToString("") { "%02x".format(it) } }

    private companion object { /** What the phone needs for itself, and the engine for what it keeps beside a model. */ const val SPARE = 300_000_000L }
}
