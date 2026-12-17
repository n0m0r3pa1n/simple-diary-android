package com.nmp90.mysimplediary.yourdata.impl.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeWholeDiary
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.yourdata.impl.domain.BookPlan
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import org.junit.Test
import java.io.File
import kotlin.time.Instant

/** Makes real books and opens them with the phone's own reader of PDF. */
class PdfBookbinderTest {
    private val context: Context = ApplicationProvider.getApplicationContext(); private val folder = File(context.cacheDir, "book").apply { deleteRecursively(); mkdirs() }; private val file = File(folder, "book.pdf"); private var id = 0L
    private val year = BookPlan(LocalDate(2026, 1, 1), LocalDate(2026, 12, 31), "2026")
    private fun note(day: LocalDate, text: String, font: EntryFont? = null, background: String? = null, level: Int? = null) = Note(++id, day, LocalTime(21, 10), text, emptyList(), level?.let { Track("feeling", it) }, background, font?.id, changed = Instant.fromEpochMilliseconds(0))
    private fun photo(name: String, w: Int = 1600, h: Int = 1200, noisy: Boolean = false): String = File(folder, "$name.jpg").also { f -> val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(Color.rgb(200, 60, 50)); if (noisy) { val r = java.util.Random(name.hashCode().toLong()); val p = Paint(); repeat(4_000) { p.color = r.nextInt() or (255 shl 24); c.drawCircle(r.nextInt(w).toFloat(), r.nextInt(h).toFloat(), 14f, p) } }; f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 88, it) }; b.recycle() }.path
    private fun binder(notes: List<Note>, photos: Map<String, String> = emptyMap()) = PdfBookbinder(context, FakeWholeDiary(FakeNotes(notes)), FakePhotos(photos), FakeTrackers(), FakeHouse("sea"), DiaryDispatchers())
    private fun bind(b: PdfBookbinder, plan: BookPlan = year): Int { val seen = ArrayList<Float>(); assertThat(runBlocking { b.bind(plan, file.toUri().toString()) { seen += it } }).isEqualTo(Outcome.Done(Unit)); assertThat(seen).isInOrder(); assertThat(seen.last()).isEqualTo(1f); return runBlocking { b.pages(plan) } }
    private fun <T> read(look: (PdfRenderer) -> T): T = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { PdfRenderer(it).use(look) }
    private fun PdfRenderer.picture(page: Int): Bitmap = openPage(page).use { p -> Bitmap.createBitmap(p.width * 2, p.height * 2, Bitmap.Config.ARGB_8888).also { it.eraseColor(Color.WHITE); p.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT) } }
    private fun Bitmap.count(what: (Int) -> Boolean): Int { val all = IntArray(width * height); getPixels(all, 0, width, 0, 0, width, height); return all.count(what) }
    private fun dark(c: Int) = Color.red(c) < 110 && Color.green(c) < 110 && Color.blue(c) < 110

    @Test fun everythingFindsItsPlace() {
        val long = "# Дълъг ден\n" + (1..60).joinToString(" ") { "Спах до късно, а после отидохме на дълга разходка в парка и пихме **кафе** с Ана." } + "\n\n- [x] хляб\n- [ ] мляко\n- круши\n\n1. едно\n2. две\n\n> цитат\n\n*курсив* и ~~старо~~"
        val notes = listOf(note(LocalDate(2026, 1, 5), long, level = 5), note(LocalDate(2026, 1, 5), "Снимка.\n\n![на плажа](photo:a)\n\nСлед нея.", background = "color:sage", level = 2)) + EntryFont.entries.mapIndexed { i, f -> note(LocalDate(2026, 3, i + 1), "# Съвсем друг шрифт, ${f.label}\nЖълтата дюля беше щастлива, че пухът, който цъфна, замръзна като гьон.", f, if (i % 2 == 0) "color:dusk" else null) }
        val pages = bind(binder(notes, mapOf("a" to photo("a")))); read { r ->
            assertThat(r.pageCount).isEqualTo(pages); assertThat(pages).isAtLeast(5); r.openPage(1).use { assertThat(it.width to it.height).isEqualTo(420 to 595) }; var red = 0
            for (p in 0 until r.pageCount) { val b = r.picture(p); File(context.getExternalFilesDir(null), "page-%02d.png".format(p)).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; if (p > 0) assertWithMessage("words on page $p").that(b.count(::dark)).isGreaterThan(200); red += b.count { Color.red(it) > 170 && Color.green(it) < 100 && Color.blue(it) < 100 } }
            // The photo is there, in its color, about as wide as the column.
            assertThat(red).isGreaterThan(200_000)
        }
    }
    @Test fun photosAndTablesCanBeLeftOut() { val notes = List(3) { note(LocalDate(2026, 5, it + 1), "ден\n![](photo:a)", level = 3) }; val b = binder(notes, mapOf("a" to photo("a"))); val with = bind(b); val without = bind(b, year.copy(photos = false, tracked = false)); assertThat(without).isLessThan(with); read { r -> assertThat(r.pageCount).isEqualTo(without); assertThat((0 until r.pageCount).sumOf { p -> r.picture(p).count { Color.red(it) > 190 && Color.green(it) < 70 && Color.blue(it) < 60 } }).isLessThan(500) } }
    @Test fun onlyTheChosenDays() { val b = binder(listOf(note(LocalDate(2025, 12, 31), "преди"), note(LocalDate(2026, 1, 1), "в"), note(LocalDate(2027, 1, 1), "след"))); assertThat(bind(b)).isEqualTo(2); assertThat(bind(b, BookPlan(LocalDate(2025, 1, 1), LocalDate(2027, 12, 31), "Всичко"))).isEqualTo(4) }
    @Test fun aYearWithManyPhotosFitsInMemoryAndInAFile() {
        val many = (1..12).associate { "p$it" to photo("p$it", 2048, 1536, noisy = true) }; val start = LocalDate(2026, 1, 1); val notes = List(150) { note(start.plus(it * 2, DateTimeUnit.DAY), "Ден $it в парка.\n![](photo:p${it % 12 + 1})", level = it % 5 + 1) }
        val took = kotlin.time.measureTime { bind(binder(notes, many)) }; android.util.Log.i("Book", "150 photos: ${file.length() / 1024} KB in $took"); assertThat(file.length()).isLessThan(60L * 1024 * 1024); read { r -> assertThat(r.pageCount).isAtLeast(75); assertThat(r.picture(r.pageCount - 1).count(::dark)).isGreaterThan(100) }
    }
    @Test fun itCanBeStopped() = runBlocking<Unit> { val many = (1..12).associate { "p$it" to photo("p$it", noisy = true) }; val notes = List(120) { note(LocalDate(2026, 1, 1).plus(it, DateTimeUnit.DAY), "а\n![](photo:p${it % 12 + 1})") }; var last = 0f; val job = launch(kotlinx.coroutines.Dispatchers.Default) { binder(notes, many).bind(year, file.toUri().toString()) { last = it } }; while (last < .2f) kotlinx.coroutines.delay(10); job.cancelAndJoin(); assertThat(last).isLessThan(1f) }
    @Test fun whereItCannotBeWrittenItIsSaid() = runBlocking<Unit> { assertThat(binder(listOf(note(LocalDate(2026, 1, 1), "а"))).bind(year, "file:///nowhere/book.pdf") {}).isEqualTo(Outcome.Failed(Outcome.Reason.NotAllowed)) }
}
