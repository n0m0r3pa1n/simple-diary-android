package com.nmp90.mysimplediary.yourdata.impl.data

import android.content.Context
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeWholeDiary
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.yourdata.impl.domain.Format
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.ZipFile
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class ZipExporterTest {
    private val context: Context = ApplicationProvider.getApplicationContext(); private val photo = File.createTempFile("photo", ".jpg", context.cacheDir).apply { writeBytes(ByteArray(5_000) { it.toByte() }) }
    private fun note(id: Long, day: Int, text: String, time: LocalTime? = null, tags: List<String> = emptyList(), track: Track? = null) = Note(id, LocalDate(2026, 12, day), time, text, tags, track, "color:sage", changed = Instant.fromEpochMilliseconds(0), uuid = "u$id")
    private val notes = FakeNotes(listOf(note(1, 13, "# Супа\nс Ана 🥣\n\n![парк](photo:1)\n\n- [x] хляб", LocalTime(21, 10), listOf("#храна", "@Ана"), Track("food", 4)), note(2, 13, "втора"), note(3, 1, "", track = Track("sleep", 1)), note(4, 14, "![](photo:gone)")))
    private val exporter = ZipExporter(context, FakeWholeDiary(notes), FakePhotos(mapOf("1" to photo.path)), FakeTrackers(), FakeClock(), DiaryDispatchers())
    private fun export(format: Format): ZipFile { val f = File.createTempFile("out", ".zip", context.cacheDir); val seen = ArrayList<Float>(); assertThat(runBlocking { exporter.export(f.toUri().toString(), format) { seen += it } }).isEqualTo(Outcome.Done(Unit)); assertThat(seen).isInOrder(); assertThat(seen.last()).isEqualTo(1f); return ZipFile(f) }
    private fun ZipFile.text(name: String) = getInputStream(getEntry(name)).readBytes().decodeToString()

    @Test fun aFileForEachDayAndAFolderWithThePhotos() {
        val zip = export(Format.Markdown); assertThat(zip.entries().asSequence().map { it.name }.toList()).containsExactly("diary/2026/2026-12-01.md", "diary/2026/2026-12-13.md", "diary/2026/2026-12-14.md", "diary/photos/1.jpg"); assertThat(zip.getInputStream(zip.getEntry("diary/photos/1.jpg")).readBytes()).isEqualTo(photo.readBytes())
        val day = zip.text("diary/2026/2026-12-13.md"); assertThat(day).contains("**21:10** · Food: good · #храна @Ана\n\n# Супа\nс Ана 🥣\n\n![парк](../photos/1.jpg)\n\n- [x] хляб\n\n---\n\nвтора\n"); assertThat(day).startsWith("# "); assertThat(zip.text("diary/2026/2026-12-01.md")).endsWith("Sleep: awful\n\n")
    }
    @Test fun everythingIsInTheJson() {
        val book = Json.parseToJsonElement(export(Format.Json).text("diary/diary.json")).jsonObject; assertThat(book["format"]!!.jsonPrimitive.content).isEqualTo("my-simple-diary"); assertThat(book["version"]!!.jsonPrimitive.content).isEqualTo("1")
        val entries = book["entries"]!!.jsonArray.map { it.jsonObject }; assertThat(entries).hasSize(4); entries[1].run { assertThat(get("id")!!.jsonPrimitive.content).isEqualTo("u1"); assertThat(get("text")!!.jsonPrimitive.content).contains("![парк](photos/1.jpg)"); assertThat(get("level")!!.jsonPrimitive.content).isEqualTo("4"); assertThat(get("background")!!.jsonPrimitive.content).isEqualTo("color:sage") }
        assertThat(entries[0]["time"]).isNull(); assertThat(book["tracked"]!!.jsonArray.map { it.jsonObject["name"]!!.jsonPrimitive.content }).containsExactly("Sleep", "Food")
    }
    @Test fun whereItCannotBeWrittenItIsSaid() = runBlocking<Unit> { assertThat(exporter.export("file:///nowhere/at/all.zip", Format.Markdown) {}).isEqualTo(Outcome.Failed(Outcome.Reason.NotAllowed)) }
}
