package com.nmp90.mysimplediary.backup.impl.data

import android.content.Context
import com.nmp90.mysimplediary.backup.impl.domain.Copy
import com.nmp90.mysimplediary.base.Outcome
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.time.Instant

/** What this phone has to remember to make copies by itself. [key] is in hex. [unused] counts for how many copies a photo in Drive has had no entry. */
@Serializable internal data class Kept(val key: String, val words: List<String>? = null, val wifiOnly: Boolean = true, val at: Long = 0, val entries: Int = 0, val photos: Int = 0, val name: String = "", val mark: String = "", val problem: Outcome.Reason? = null, val unused: Map<String, Int> = emptyMap()) {
    val last: Copy? get() = if (at == 0L) null else Copy(Instant.fromEpochMilliseconds(at), entries, photos, name)
}

/**
 * A small file that the system's own backup leaves out: a new phone must not believe that it has a backup that nobody has opened there.
 * The diary lies beside it unlocked, so locking this one would protect nothing.
 */
@Inject @SingleIn(AppScope::class)
class Vault(context: Context) {
    private val file = File(context.noBackupFilesDir, "backup.json")
    private val now = MutableStateFlow(runCatching { Json.decodeFromString(Kept.serializer(), file.readText()) }.getOrNull())
    internal val kept: StateFlow<Kept?> get() = now

    @Synchronized internal fun put(new: Kept?) {
        if (new == null) file.delete() else { val half = File(file.path + ".half"); half.outputStream().use { it.write(Json.encodeToString(Kept.serializer(), new).encodeToByteArray()); it.fd.sync() }; half.renameTo(file) }
        now.value = new
    }
    internal fun update(how: (Kept) -> Kept) { now.value?.let { put(how(it)) } }
}
