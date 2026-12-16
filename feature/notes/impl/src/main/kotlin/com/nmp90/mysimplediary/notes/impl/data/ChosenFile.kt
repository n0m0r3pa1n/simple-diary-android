package com.nmp90.mysimplediary.notes.impl.data

import android.content.Context
import androidx.core.net.toUri
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.impl.domain.OutFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.IOException

@Inject @ContributesBinding(AppScope::class)
class ChosenFile(private val context: Context, private val dispatchers: DiaryDispatchers) : OutFile {
    override suspend fun write(address: String, text: String): Outcome<Unit> = withContext(dispatchers.io + NonCancellable) {
        try { (context.contentResolver.openOutputStream(address.toUri(), "wt") ?: throw IOException("nowhere to write")).use { it.write(text.encodeToByteArray()) }; Outcome.Done(Unit) }
        catch (_: SecurityException) { Outcome.Failed(Outcome.Reason.NotAllowed) } catch (_: IOException) { Outcome.Failed(Outcome.Reason.NoSpace) }
    }
}
