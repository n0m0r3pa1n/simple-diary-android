package com.nmp90.mysimplediary.yourdata.impl.data

import android.content.Context
import android.provider.DocumentsContract
import android.system.ErrnoException
import android.system.OsConstants
import androidx.core.net.toUri
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.api.domain.WholeDiary
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.ui.text
import com.nmp90.mysimplediary.yourdata.impl.domain.Exporter
import com.nmp90.mysimplediary.yourdata.impl.domain.Format
import com.nmp90.mysimplediary.yourdata.impl.domain.Papers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.toJavaLocalDate
import java.io.File
import java.io.IOException
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Inject @ContributesBinding(AppScope::class)
class ZipExporter(private val context: Context, private val diary: WholeDiary, private val photos: Photos, private val trackers: Trackers, private val clock: DiaryClock, private val dispatchers: DiaryDispatchers) : Exporter {
    override suspend fun export(address: String, format: Format, progress: (Float) -> Unit): Outcome<Unit> = withContext(dispatchers.io) {
        try {
            val stream = context.contentResolver.openOutputStream(address.toUri(), "wt") ?: throw IOException("nothing at the address")
            ZipOutputStream(stream.buffered()).use { zip ->
                val notes = diary.entries(); val all = trackers.all.first(); val pictures = Papers.photosIn(notes); val days = notes.groupBy { it.day }; val steps = days.size + pictures.size + 1; var done = 0
                fun put(name: String, write: () -> Unit) { coroutineContext.ensureActive(); zip.putNextEntry(ZipEntry("diary/$name").apply { time = clock.now().toEpochMilliseconds() }); write(); zip.closeEntry(); progress(++done / steps.toFloat()) }
                when (format) {
                    Format.Markdown -> { val long = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(context.resources.configuration.locales[0])
                        for ((day, entries) in days) put(Papers.fileOf(day)) { zip.write(Papers.day(day.toJavaLocalDate().format(long), entries) { n -> n.track?.let { t -> all.firstOrNull { it.id == t.tracker }?.let { "${it.name.text(context)}: ${Level.of(t.level)?.let { l -> context.getString(l.title).lowercase() }}" } } }.encodeToByteArray()) } }
                    Format.Json -> put("diary.json") { zip.write(Papers.json(notes, all.filter { t -> notes.any { it.track?.tracker == t.id } }.map { Papers.Tracked(it.id, it.name.text(context), it.character, it.tint) }, "${clock.now()}").encodeToByteArray()) }
                }
                // Photos are packed already; packing them again only costs time.
                zip.setLevel(Deflater.NO_COMPRESSION)
                for (id in pictures) photos.path(id)?.let { path -> put("photos/$id.jpg") { File(path).inputStream().use { it.copyTo(zip) } } }
            }
            progress(1f); Outcome.Done(Unit)
        } catch (e: CancellationException) { forget(address); throw e } catch (e: IOException) {
            forget(address); Outcome.Failed(if (generateSequence<Throwable>(e) { it.cause }.any { it is ErrnoException && it.errno == OsConstants.ENOSPC }) Outcome.Reason.NoSpace else Outcome.Reason.NotAllowed)
        } catch (_: SecurityException) { Outcome.Failed(Outcome.Reason.NotAllowed) }
    }
    private fun forget(address: String) { runCatching { DocumentsContract.deleteDocument(context.contentResolver, address.toUri()) } }
}
