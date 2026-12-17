package com.nmp90.mysimplediary.yourdata.impl.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeWholeDiary
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.yourdata.impl.domain.BookPlan
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.DeflaterOutputStream
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class) @Config(sdk = [35]) @GraphicsMode(GraphicsMode.Mode.NATIVE)
class PdfJoinerTest {
    private val latin = Charsets.ISO_8859_1
    private fun packed(b: ByteArray) = ByteArrayOutputStream().also { o -> DeflaterOutputStream(o).use { it.write(b) } }.toByteArray()
    /** A small PDF, built as Android builds them. The length of the words is an object of its own. */
    private fun pdf(pages: Int, picture: ByteArray? = null, side: Int = 0): ByteArray {
        val o = ByteArrayOutputStream(); val at = ArrayList<Int>(); fun add(s: String, stream: ByteArray? = null) { at += o.size(); o.write("${at.size} 0 obj\n$s".toByteArray(latin)); if (stream != null) { o.write("\nstream\n".toByteArray()); o.write(stream); o.write("\nendstream".toByteArray()) }; o.write("\nendobj\n".toByteArray()) }
        o.write("%PDF-1.4\n".toByteArray()); add("<</Type /Catalog\n/Pages 2 0 R>>"); add("<</Type /Pages\n/Kids [${(0 until pages).joinToString(" ") { "${3 + it} 0 R" }}]\n/Count $pages>>"); val words = "BT (12 0 R is not a reference here) Tj ET".toByteArray()
        repeat(pages) { add("<</Type /Page\n/Parent 2 0 R\n/MediaBox [0 0 420 595]\n/Contents ${3 + pages} 0 R>>") }; add("<</Length ${4 + pages} 0 R>>", words); add("${words.size}"); if (picture != null) add("<</Type /XObject\n/Subtype /Image\n/Width $side\n/Height $side\n/ColorSpace /DeviceRGB\n/BitsPerComponent 8\n/Filter /FlateDecode\n/Length ${picture.size}>>", picture)
        val table = o.size(); o.write("xref\n0 ${at.size + 1}\n0000000000 65535 f \n${at.joinToString("") { "%010d 00000 n \n".format(it) }}trailer\n<</Size ${at.size + 1}\n/Root 1 0 R>>\nstartxref\n$table\n%%EOF".toByteArray(latin)); return o.toByteArray()
    }
    private fun join(vararg parts: ByteArray) = ByteArrayOutputStream().also { o -> PdfJoiner(o).run { parts.forEach(::add); finish() } }.toByteArray()
    /** Follows the references from the root, as a reader does. */
    private fun objects(b: ByteArray): Map<Int, String> { val s = String(b, latin); val table = s.substringAfterLast("startxref\n").substringBefore('\n').toInt(); val lines = s.substring(table).lines(); assertThat(lines[0]).isEqualTo("xref"); return (1 until lines[1].split(' ')[1].toInt()).mapNotNull { i -> lines[2 + i].takeIf { it.endsWith("n ") }?.let { l -> val from = l.take(10).toInt(); assertThat(s.startsWith("$i 0 obj", from)).isTrue(); i to s.substring(from, s.indexOf("endobj", from)) } }.toMap() }

    @Test fun `all pages hang on one root and every reference leads somewhere`() {
        val all = objects(join(pdf(3), pdf(1), pdf(2))); val root = all.getValue(2); assertThat(root).contains("/Count 6"); val kids = Regex("(\\d+) 0 R").findAll(root).map { it.groupValues[1].toInt() }.toList(); assertThat(kids).hasSize(3); for (k in kids) assertThat(all.getValue(k)).contains("/Parent 2 0 R")
        val pages = all.filterValues { "/Type /Page\n" in it }; assertThat(pages).hasSize(6); for (p in pages.values) { val (parent, words) = Regex("(\\d+) 0 R").findAll(p).map { it.groupValues[1].toInt() }.toList(); assertThat(parent in kids).isTrue(); assertThat(all.getValue(words)).contains("(12 0 R is not a reference here)"); assertThat(all.getValue(words)).contains("/Length 41>>") }
    }
    @Test fun `photos go in as JPEG and small pictures as they are`() {
        val points = ByteArray(300 * 300 * 3) { i -> if (i % 3 == 0) -56 else (i / 900 % 50).toByte() }; val out = join(pdf(1, packed(points.also { java.util.Random(1).run { for (i in it.indices step 7) it[i] = nextInt().toByte() } }), 300)); val s = String(out, latin); assertThat(s).contains("/DCTDecode"); assertThat(s).doesNotContain("/FlateDecode")
        val image = objects(out).values.single { "/Image" in it }; val length = Regex("/Length (\\d+)").find(image)!!.groupValues[1].toInt(); val from = s.indexOf("stream\n", s.indexOf("/DCTDecode")) + 7; BitmapFactory.decodeByteArray(out, from, length).run { assertThat(width to height).isEqualTo(300 to 300) }
        assertThat(String(join(pdf(1, packed(ByteArray(40 * 40 * 3)), 40)), latin)).contains("/FlateDecode"); assertThat(String(join(pdf(1, ByteArray(99) { 7 }, 300)), latin)).contains("/FlateDecode")
    }
    @Test fun `what is not a PDF is refused`() { for (bad in listOf(ByteArray(0), "hello".toByteArray(), pdf(1).copyOf(200))) assertThrows(IllegalArgumentException::class.java) { join(bad) } }

    @Test fun `the pages are counted as they will be printed`() = runBlocking<Unit> {
        val context: Context = ApplicationProvider.getApplicationContext(); val photo = File(context.cacheDir, "p.png").apply { outputStream().use { android.graphics.Bitmap.createBitmap(800, 600, android.graphics.Bitmap.Config.ARGB_8888).compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) } }; var id = 0L
        fun note(month: Int, text: String, level: Int? = 4, font: String? = null, background: String? = null) = Note(++id, LocalDate(2026, month, 3), kotlinx.datetime.LocalTime(9, 5), text, listOf("#walk"), level?.let { Track("feeling", it) }, background, font, changed = Instant.fromEpochMilliseconds(0))
        val year = BookPlan(LocalDate(2026, 1, 1), LocalDate(2026, 12, 31), "2026")
        suspend fun pages(plan: BookPlan, vararg notes: Note) = PdfBookbinder(context, FakeWholeDiary(FakeNotes(notes.toList())), FakePhotos(mapOf("p" to photo.path)), FakeTrackers(), FakeHouse(), DiaryDispatchers()).pages(plan)
        assertThat(pages(year)).isEqualTo(1); assertThat(pages(year, note(1, "а"), note(2, "б"))).isEqualTo(3); val long = (1..900).joinToString(" ") { "дума" }; assertThat(pages(year, note(1, long))).isAtLeast(4); assertThat(pages(year, note(1, "# Ден\n- [x] хляб\n1. едно\n![м](photo:p)\n![](photo:p)\n![](photo:lost)\n> край **на** *всичко* ~~и~~ https://a.bg", font = EntryFont.Script.id, background = "color:dusk"))).isAtLeast(3); assertThat(pages(year.copy(photos = false, tracked = false), note(1, "![](photo:p)\n![](photo:p)", null))).isEqualTo(2)
    }
}
