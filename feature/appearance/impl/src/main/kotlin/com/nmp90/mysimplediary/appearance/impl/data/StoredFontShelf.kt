package com.nmp90.mysimplediary.appearance.impl.data

import android.content.Context
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.nmp90.mysimplediary.appearance.impl.domain.AddedFont
import com.nmp90.mysimplediary.appearance.impl.domain.FontFile
import com.nmp90.mysimplediary.appearance.impl.domain.FontShelf
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.richtext.OwnFonts
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Looks at every file before taking it in: a spoiled font could close the diary each time it is opened. */
@Inject @ContributesBinding(AppScope::class)
class StoredFontShelf(private val context: Context, private val dispatchers: DiaryDispatchers) : FontShelf {
    override suspend fun all(): List<EntryFont> = withContext(dispatchers.io) { OwnFonts.all() }
    override suspend fun remove(font: EntryFont) = withContext(dispatchers.io + NonCancellable) { OwnFonts.remove(font.id) }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun add(address: String): Outcome<AddedFont> = withContext(dispatchers.io + NonCancellable) {
        try {
            val bytes = context.contentResolver.openInputStream(address.toUri())?.use { s -> s.readBytes(MOST) } ?: return@withContext Outcome.Failed(Outcome.Reason.Damaged)
            val font = FontFile.read(bytes)?.takeIf { it.latin || it.cyrillic } ?: return@withContext Outcome.Failed(Outcome.Reason.Damaged)
            val name = Uuid.random().toHexString(); val file = OwnFonts.fileFor(name, label(address), font.scale); val folder = file.parentFile!!; folder.mkdirs()
            val half = File(folder, "$name.half"); try { half.outputStream().use { it.write(bytes); it.fd.sync() }; if (!half.renameTo(file)) throw IOException("not renamed") } finally { half.delete() }
            Outcome.Done(AddedFont(OwnFonts.of("own:$name")!!, font.cyrillic))
        } catch (_: SecurityException) { Outcome.Failed(Outcome.Reason.NotAllowed) } catch (_: IOException) { Outcome.Failed(Outcome.Reason.NoSpace) }
    }

    private fun java.io.InputStream.readBytes(most: Int): ByteArray? { val out = java.io.ByteArrayOutputStream(); val part = ByteArray(64 * 1024); while (true) { val n = read(part); if (n < 0) return out.toByteArray(); out.write(part, 0, n); if (out.size() > most) return null } }
    private fun label(address: String): String {
        val uri = address.toUri(); val name = runCatching { context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() ?: uri.lastPathSegment.orEmpty()
        return name.substringAfterLast('/').substringBeforeLast('.').replace(Regex("[-_]+"), " ").trim().ifEmpty { "Font" }
    }
    private companion object { const val MOST = 16 * 1024 * 1024 }
}
