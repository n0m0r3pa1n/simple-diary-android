package com.nmp90.mysimplediary.photos.impl.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.system.ErrnoException
import android.system.OsConstants
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.notes.api.domain.PhotosInUse
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.photos.impl.domain.Size
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.days
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class)
class StoredPhotos(private val context: Context, private val dispatchers: DiaryDispatchers) : Photos {
    /** Left out of the system's backup in the app's xml/backup_content and xml/data_extraction. */
    internal val folder = File(context.filesDir, "photos")
    private val boxes = ConcurrentHashMap<String, Channel<String>>()
    private fun box(place: String) = boxes.getOrPut(place) { Channel(Channel.UNLIMITED) }

    override fun path(id: String): String? = File(folder, "$id.jpg").takeIf { NAME.matches(id) && it.length() > 0 }?.path
    override fun chosenFor(place: String): Flow<String> = box(place).receiveAsFlow()
    override fun hand(place: String, id: String) { box(place).trySend(id) }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun add(address: String): Outcome<String> = withContext(dispatchers.io + NonCancellable) {
        val id = Uuid.random().toHexString(); val half = File(folder, "$id.half")
        try {
            val small = read(address) ?: return@withContext Outcome.Failed(Outcome.Reason.Damaged)
            folder.mkdirs(); half.outputStream().use { if (!small.compress(Bitmap.CompressFormat.JPEG, 86, it)) throw IOException("not written"); it.fd.sync() }
            if (half.renameTo(File(folder, "$id.jpg"))) Outcome.Done(id) else Outcome.Failed(Outcome.Reason.NoSpace)
        } catch (_: SecurityException) { Outcome.Failed(Outcome.Reason.NotAllowed) } catch (e: IOException) {
            Outcome.Failed(if (generateSequence<Throwable>(e) { it.cause }.any { it is ErrnoException && it.errno == OsConstants.ENOSPC }) Outcome.Reason.NoSpace else Outcome.Reason.Damaged)
        } catch (_: OutOfMemoryError) { Outcome.Failed(Outcome.Reason.Damaged) } finally { half.delete() }
    }

    override suspend fun keep(id: String, picture: ByteArray): Boolean = withContext(dispatchers.io + NonCancellable) {
        if (!NAME.matches(id)) return@withContext false; val half = File(folder, "$id.half")
        try { folder.mkdirs(); half.outputStream().use { it.write(picture); it.fd.sync() }; half.renameTo(File(folder, "$id.jpg")) } catch (_: IOException) { false } finally { half.delete() }
    }

    /** Small, the right way up, and only the picture: nothing that the camera wrote beside it, such as the place, goes into the diary. */
    private fun read(address: String): Bitmap? {
        fun open() = context.contentResolver.openInputStream(address.toUri()) ?: throw IOException("nothing at the address")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }; open().use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val raw = open().use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = Size.sample(bounds.outWidth, bounds.outHeight) }) } ?: return null
        val turn = open().use { s -> ExifInterface(s).run { Matrix().apply { if (isFlipped) postScale(-1f, 1f); postRotate(rotationDegrees.toFloat()) } } }
        val (w, h) = Size.fit(raw.width, raw.height); turn.preScale(w.toFloat() / raw.width, h.toFloat() / raw.height)
        val turned = if (turn.isIdentity) raw else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, turn, true)
        // A JPEG has no transparency; on white a drawing looks as it did.
        return if (!turned.hasAlpha()) turned else Bitmap.createBitmap(turned.width, turned.height, Bitmap.Config.ARGB_8888).also { Canvas(it).run { drawColor(Color.WHITE); drawBitmap(turned, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG)) } }
    }

    private companion object { val NAME = Regex("[A-Za-z0-9-]+") }
}

/** Erases the photos that no entry shows any more. Those of the last day stay: the entry may not be written down yet, or the person may take the change back. */
@Inject @ContributesIntoSet(AppScope::class)
class PhotoTidying(private val photos: StoredPhotos, private val inUse: PhotosInUse, private val clock: DiaryClock, private val dispatchers: DiaryDispatchers) : StartTask {
    override suspend fun run() { clock.days().collect { tidy() } }
    internal suspend fun tidy() = withContext(dispatchers.io) {
        val files = photos.folder.listFiles().orEmpty(); if (files.isEmpty()) return@withContext
        val used = inUse.ids(); val before = (clock.now() - 1.days).toEpochMilliseconds()
        for (f in files) if (f.nameWithoutExtension !in used && f.lastModified() < before) f.delete()
    }
}
