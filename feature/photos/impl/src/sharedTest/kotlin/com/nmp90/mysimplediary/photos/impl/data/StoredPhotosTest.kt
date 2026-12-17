package com.nmp90.mysimplediary.photos.impl.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.api.domain.PhotosInUse
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

@RunWith(AndroidJUnit4::class)
class StoredPhotosTest {
    private val context: Context = ApplicationProvider.getApplicationContext(); private val photos = StoredPhotos(context, DiaryDispatchers())
    @Before fun empty() { photos.folder.deleteRecursively() }

    /** Red in the upper left corner, so that one sees which way is up. */
    private fun picture(w: Int, h: Int, orientation: Int = 1, format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG, background: Int = Color.BLUE): File {
        val f = File.createTempFile("from", ".img", context.cacheDir); val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(b).run { drawColor(background); drawRect(0f, 0f, w / 4f, h / 4f, Paint().apply { color = Color.RED }) }; f.outputStream().use { b.compress(format, 95, it) }
        if (format == Bitmap.CompressFormat.JPEG) ExifInterface(f.path).run { setAttribute(ExifInterface.TAG_ORIENTATION, "$orientation"); setLatLong(42.69, 23.32); setAttribute(ExifInterface.TAG_MAKE, "Camera"); saveAttributes() }
        return f
    }
    private suspend fun added(f: File) = (photos.add(f.toUri().toString()) as Outcome.Done).value
    private fun kept(id: String): Bitmap = BitmapFactory.decodeFile(photos.path(id))
    private fun red(c: Int) = Color.red(c) > 180 && Color.blue(c) < 80

    @Test fun aBigPhotoIsMadeSmall() = runBlocking<Unit> { kept(added(picture(3000, 1500))).run { assertThat(width to height).isEqualTo(2048 to 1024) }; kept(added(picture(300, 200))).run { assertThat(width to height).isEqualTo(300 to 200) } }
    @Test fun itStandsUprightHoweverThePhoneWasHeld() = runBlocking<Unit> {
        // Where the red corner must come to, for each of the eight ways a camera may write a photo.
        for ((o, corner) in mapOf(1 to "lt", 2 to "rt", 3 to "rb", 4 to "lb", 5 to "lt", 6 to "rt", 7 to "rb", 8 to "lb")) {
            val b = kept(added(picture(400, 200, o))); assertWithMessage("shape $o").that(b.width to b.height).isEqualTo(if (o < 5) 400 to 200 else 200 to 400)
            val at = listOf("lt" to (5 to 5), "rt" to (b.width - 6 to 5), "rb" to (b.width - 6 to b.height - 6), "lb" to (5 to b.height - 6)).filter { (_, p) -> red(b.getPixel(p.first, p.second)) }.map { it.first }; assertWithMessage("corner $o").that(at).containsExactly(corner)
        }
    }
    @Test fun thePlaceAndTheCameraAreLeftOut() = runBlocking<Unit> { val from = picture(400, 200); assertThat(ExifInterface(from.path).latLong).isNotNull(); val e = ExifInterface(photos.path(added(from))!!); assertThat(e.latLong).isNull(); assertThat(e.getAttribute(ExifInterface.TAG_MAKE)).isNull(); assertThat(File(photos.path(added(from))!!).readBytes().decodeToString()).doesNotContain("Camera") }
    @Test fun aDrawingWithoutABackgroundIsOnWhite() = runBlocking<Unit> { assertThat(kept(added(picture(100, 100, format = Bitmap.CompressFormat.PNG, background = Color.TRANSPARENT))).getPixel(90, 90)).isEqualTo(Color.WHITE) }
    @Test fun whatIsNotAPhotoIsRefusedAndLeavesNothing() = runBlocking<Unit> {
        val text = File.createTempFile("text", ".jpg", context.cacheDir).apply { writeText("not a photo") }; val gone = File(context.cacheDir, "gone.jpg"); val half = picture(800, 800).let { f -> File(context.cacheDir, "half.jpg").apply { writeBytes(f.readBytes().copyOf(60)) } }
        for (f in listOf(text, gone, half)) assertWithMessage(f.name).that(photos.add(f.toUri().toString())).isEqualTo(Outcome.Failed(Outcome.Reason.Damaged)); assertThat(photos.folder.listFiles().orEmpty()).isEmpty()
    }
    @Test fun theCameraWritesToAnAddressOfOursAndNothingStays() = runBlocking<Unit> {
        val camera = PhoneCamera(context); val film = camera.film(); assertThat(film).startsWith("content://${context.packageName}.camera/"); context.contentResolver.openOutputStream(film.toUri())!!.use { it.write(picture(40, 20).readBytes()) }
        kept((photos.add(film) as Outcome.Done).value).run { assertThat(width to height).isEqualTo(40 to 20) }; camera.clear(); assertThat(photos.add(film)).isInstanceOf(Outcome.Failed::class.java); camera.there
    }
    @Test fun aPhotoFromABackupIsPutUnderItsOwnName() = runBlocking<Unit> { assertThat(photos.keep("abc1", ByteArray(9) { 3 })).isTrue(); assertThat(File(photos.path("abc1")!!).readBytes()).isEqualTo(ByteArray(9) { 3 }); assertThat(photos.keep("../databases/notes", ByteArray(1))).isFalse(); assertThat(photos.folder.list()).asList().containsExactly("abc1.jpg") }
    @Test fun anUnknownIdHasNoPicture() { assertThat(photos.path("nope")).isNull(); assertThat(photos.path("../databases/notes")).isNull(); assertThat(photos.path("")).isNull() }
    @Test fun aChosenPhotoIsHandedOverOnceAndToItsPlace() = runBlocking<Unit> { photos.hand("a", "1"); photos.hand("b", "2"); assertThat(photos.chosenFor("b").first()).isEqualTo("2"); assertThat(photos.chosenFor("a").first()).isEqualTo("1") }
    @Test fun onlyWhatNothingShowsIsErased() = runBlocking<Unit> {
        val used = added(picture(10, 10)); val old = added(picture(10, 10)); val clock = FakeClock(); fun age(id: String, of: kotlin.time.Duration) = File(photos.path(id)!!).setLastModified((clock.now() - of).toEpochMilliseconds())
        age(used, 90.days); age(old, 2.days); val new = added(picture(10, 10)); age(new, 3.hours); PhotoTidying(photos, object : PhotosInUse { override suspend fun ids() = setOf(used) }, clock, DiaryDispatchers()).let { t -> val day = launch { t.run() }; kotlinx.coroutines.withTimeout(5_000) { while (photos.path(old) != null) kotlinx.coroutines.delay(20) }; day.cancel() }
        assertThat(photos.path(used)).isNotNull(); assertThat(photos.path(old)).isNull(); assertThat(photos.path(new)).isNotNull()
    }
}
