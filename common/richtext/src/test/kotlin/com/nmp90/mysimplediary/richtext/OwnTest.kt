package com.nmp90.mysimplediary.richtext

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import org.junit.Test
import java.io.File
import kotlin.random.Random

class OwnTest : PictureTest() {
    private val folder = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "own").apply { deleteRecursively(); mkdirs() }
    private fun photo(name: String, w: Int, h: Int, color: (Int, Int) -> Int) = File(folder, "$name.png").also { f ->
        val picture = Bitmap.createBitmap(IntArray(w * h) { color(it % w, it / w) }, w, h, Bitmap.Config.ARGB_8888); f.outputStream().use { out -> picture.compress(Bitmap.CompressFormat.PNG, 100, out) }
    }.path
    private fun gray(v: Int) = 0xFF000000.toInt() or (v shl 16) or (v shl 8) or v

    @Test fun `light photos get dark ink, dark ones light ink, calm ones almost no veil`() {
        Readable.measure("a", photo("a", 300, 400) { _, _ -> gray(240) })!!.run { assertThat(dark).isFalse(); assertThat(veil).isEqualTo(0f) }; Readable.measure("b", photo("b", 400, 300) { _, _ -> 0xFF10203A.toInt() })!!.run { assertThat(dark).isTrue(); assertThat(veil).isEqualTo(0f) }
    }
    @Test fun `on any photo the words can be read`() {
        val r = Random(3); for (photo in List(20) { val base = r.nextInt(256); IntArray(39 * 35) { gray((base + r.nextInt(-120, 120)).coerceIn(0, 255)) } } + listOf(IntArray(39 * 35) { if (it % 2 == 0) gray(0) else gray(255) })) {
            val own = Readable.measure("x", photo); assertThat(own.veil).isAtMost(.9f); val p = own.paper
            val bad = photo.count { c ->
                fun m(s: Int, of: Float) = ((c shr s and 255) * (1 - own.veil) + of * 255 * own.veil).toInt()
                Readable.contrast(0xFF000000.toInt() or (m(16, p.red) shl 16) or (m(8, p.green) shl 8) or m(0, p.blue), if (own.dark) 0xFFE3E4EC.toInt() else 0xFF3F4542.toInt()) < 4.3 }
            assertWithMessage(own.id).that(bad).isAtMost(photo.size / 40)
        }
    }
    @Test fun `it is the same from its name alone, and a spoiled name is no backdrop`() {
        val own = Readable.measure("3fa9-x", IntArray(39 * 35) { gray(it % 200) }); val same = Backdrop.of(own.id)!! as Backdrop.Own; assertThat(same).isEqualTo(own); assertThat(listOf(same.photo, same.dark, same.veil, same.free)).isEqualTo(listOf(own.photo, own.dark, own.veil, false)); assertThat(same.paper).isEqualTo(own.paper); assertThat(same.hashCode()).isEqualTo(own.hashCode())
        for (bad in listOf("photo:a", "photo:a:dark:12345:10", "photo:../x:dark:123456:10", "photo:a:green:123456:10")) assertWithMessage(bad).that(Backdrop.of(bad)).isNull()
        assertThat(Readable.measure("no", "/nowhere.jpg")).isNull(); assertThat(Readable.measure("no", File(folder, "t").apply { writeText("text") }.path)).isNull()
    }
    @Test fun `a busy photo under words`() {
        val path = photo("busy", 390, 600) { x, y -> if ((x / 13 + y / 13) % 2 == 0) 0xFFF6E7B0.toInt() else 0xFF2C5F8A.toInt() }; val own = Readable.measure("busy", path)!!; PhotoPictures.load(path, 1072)
        picture("own-photo", Views.take(1)) { CompositionLocalProvider(LocalPhotoPath provides { if (it == "busy") path else null }) { BackdropPage(own, Modifier.fillMaxSize()) { Text("A long walk in the park, then coffee with Ana.\nДълга разходка в парка.", Modifier.padding(24.dp), style = EntryFont.Friendly.text()) } } }
    }
    @Test fun `fonts of the person are found by their files`() {
        val fonts = File(folder, "fonts").apply { mkdirs() }; OwnFonts.keepIn(fonts); assertThat(OwnFonts.all()).isEmpty(); assertThat(EntryFont.of("own:abc")).isEqualTo(EntryFont.Friendly)
        File("src/main/res/font/marck_400.ttf").copyTo(OwnFonts.fileFor("abc", "Моят почерк. 100%", 1.2f)); File(fonts, "junk.txt").writeText("x"); val mine = EntryFont.of("own:abc"); assertThat(mine.label).isEqualTo("Моят почерк. 100%"); assertThat(mine.scale).isEqualTo(1.2f); assertThat(mine.free).isFalse(); assertThat(OwnFonts.all()).containsExactly(mine)
        OwnFonts.remove("own:abc"); assertThat(OwnFonts.all()).isEmpty(); assertThat(EntryFont.of("own:abc")).isEqualTo(EntryFont.Friendly); assertThat("$mine").isEqualTo("own:abc")
    }
}
