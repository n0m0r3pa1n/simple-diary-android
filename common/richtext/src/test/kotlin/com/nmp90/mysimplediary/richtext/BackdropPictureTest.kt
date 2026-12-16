package com.nmp90.mysimplediary.richtext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import org.junit.Before
import org.junit.Test
import org.robolectric.annotation.Config

class BackdropPictureTest : PictureTest() {
    private fun contrast(a: Color, b: Color): Float { val (x, y) = listOf(a.luminance(), b.luminance()).sortedDescending(); return (x + .05f) / (y + .05f) }
    private fun load(tiny: Boolean, of: List<Backdrop.Picture> = Backdrop.pictures) = of.map { BackdropPictures.load(ApplicationProvider.getApplicationContext(), it, tiny) }
    @Before fun small() { load(true) }

    @Test fun `words can be read in the calm part of every picture`() {
        for (p in Backdrop.pictures) {
            val map = load(true, listOf(p)).single().toPixelMap(); val all = (map.height * 6 / 100..(map.height * CALM).toInt()).flatMap { y -> (0 until map.width step 2).map { x -> contrast(p.ink, map[x, y]) } }.sorted()
            // Stars are light on light; they are a few points and not a place for a letter.
            assertWithMessage("${p.id}, 95 of 100 points").that(all[all.size * 5 / 100]).isAtLeast(4.5f)
        }
    }
    @Test fun `words can be read everywhere on the sheet`() {
        for (p in Backdrop.pictures) { val map = load(true, listOf(p)).single().toPixelMap(); val sheet = p.paper.copy(alpha = SHEET); var worst = 99f; for (y in 0 until map.height step 2) for (x in 0 until map.width step 2) worst = minOf(worst, contrast(p.ink, sheet.compositeOver(map[x, y]))); assertWithMessage(p.id).that(worst).isAtLeast(4.5f) }
    }
    @Test fun `words can be read on every color and in every list`() { for (b in Backdrop.all) { assertWithMessage(b.id).that(contrast(b.ink, b.paper)).isAtLeast(7f); assertWithMessage("${b.id}, quiet").that(contrast(b.quietInk, b.paper)).isAtLeast(4.5f) } }

    @Test fun `what is kept with entries never changes`() {
        assertThat(Backdrop.all.map { it.id }.toSet()).hasSize(28); assertThat(Backdrop.colors.map { it.id }).containsAtLeast("color:paper", "color:sage", "color:forest"); assertThat(Backdrop.pictures.filter { it.free }.map { it.id }).containsExactly("scene:spring-orchard", "scene:summer-sea", "scene:autumn-lake", "scene:winter-aurora", "scene:animal-fox", "scene:calm-mist")
        assertThat(EntryFont.entries.map { it.id }).containsExactly("nunito", "literata", "caveat", "lora", "comfortaa", "pangolin", "marck", "jetbrains").inOrder(); assertThat(EntryFont.entries.filter { it.free }).hasSize(3)
    }
    @Test fun `an unknown name is shown as usual`() { for (id in listOf(null, "", "scene:dragon", "photo:123", "nunito")) assertWithMessage("$id").that(Backdrop.of(id)).isNull(); for (id in listOf(null, "papyrus", "file:1")) assertThat(EntryFont.of(id)).isEqualTo(EntryFont.Friendly); assertThat(Backdrop.of("scene:animal-fox")).isNotNull() }

    @Test fun tiles() = picture("backdrops", Views.take(1), accessible = false) { FlowRow(maxItemsInEachRow = 5, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { for (b in Backdrop.all) BackdropImage(b, Modifier.size(74.dp, 100.dp), tiny = true) } }

    @Test fun `a short entry is on the sky`() = entry("short", 2)
    @Test fun `a long entry is on a sheet`() = entry("long", 9)
    private fun entry(name: String, times: Int) {
        val fox = Backdrop.of("scene:animal-fox") as Backdrop.Picture; load(false, listOf(fox)); val line = "Спах до късно и отидох на дълга разходка в парка. The air was cold and clear. "
        picture("backdrop-$name", Views.take(1), accessible = false) { BackdropPage(fox, Modifier.size(390.dp, 844.dp)) { OnBackdrop(fox, (844 * CALM * 2.75f).toInt() - 66, Modifier.padding(24.dp)) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Calm Sunday", style = EntryFont.Friendly.heading()); Text(line.repeat(times), style = EntryFont.Friendly.text()) } } } }
    }

    @Test @Config(qualifiers = "w390dp-h1100dp-440dpi") fun fonts() = picture("fonts", Views.take(1), accessible = false) { Column(Modifier.background(Color(0xFFFCE6D8)).fillMaxSize().padding(16.dp), Arrangement.spacedBy(10.dp)) { for (f in EntryFont.entries) { Text("${f.label}: Спокойна неделя", style = f.heading()); Text("Щъркел, ябълка, жълъд. Quick brown fox 0123 „да“ – €№", style = f.text()) } } }
}
