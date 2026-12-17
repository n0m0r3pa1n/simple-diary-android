package com.nmp90.mysimplediary.editor.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.core.app.ApplicationProvider
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.BackdropPictures
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.editor.impl.domain.Asked
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Before
import org.junit.Test

internal val sunday = LocalDate(2026, 12, 13)
internal val monday = LocalDate(2026, 12, 14)
internal const val CALM_SUNDAY = "# Calm Sunday\nSlept in and went for a **long walk** in the park. The air was *cold and clear*.\n\n- [x] coffee with Ana\n- [x] finish the book\n- [ ] no screens after 9 pm, so that I sleep well and wake up in time\n\n> Градът най-сетне беше тих.\n\n- хляб\n- мляко"
private val cat = Tracker("feeling", Words.Plain("Feeling"), Words.Plain("How are you?"), "cat")
private val written = EditorState(sunday, monday, LocalTime(21, 10), listOf("#walk", "#friends", "@Ana"), known = listOf("#walk", "#friends"), blank = false, tracker = cat, level = 5)

class EditorScreenPictureTest : PictureTest() {
    private val fox = Backdrop.of("scene:animal-fox") as Backdrop.Picture
    @Before fun load() { BackdropPictures.load(ApplicationProvider.getApplicationContext(), fox, false) }
    private fun words(text: String) = EditorActions(text = { text })

    @Test fun written() = picture("editor") { EditorScreen(written, words(CALM_SUNDAY)) }
    @Test fun `an empty page`() = picture("editor-empty") { EditorScreen(EditorState(monday, monday, question = Asked(monday, 15), tracker = cat), words("")) }
    @Test fun `on a backdrop`() = picture("editor-backdrop", Views.take(3)) { EditorScreen(written.copy(backdrop = fox, font = EntryFont.Bookish), words("# Calm Sunday\nSlept in and went for a **long walk**.")) }
    @Test fun `long on a backdrop`() = picture("editor-backdrop-long", Views.take(1)) { EditorScreen(written.copy(backdrop = fox), words("$CALM_SUNDAY\n$CALM_SUNDAY")) }
    @Test fun `on a dark color`() = picture("editor-dark-paper", Views.take(1)) { EditorScreen(written.copy(backdrop = Backdrop.of("color:forest"), font = EntryFont.Handwritten, size = 21), words(CALM_SUNDAY)) }
    @Test fun `with a photo`() {
        val file = java.io.File.createTempFile("photo", ".jpg"); android.graphics.Bitmap.createBitmap(900, 600, android.graphics.Bitmap.Config.ARGB_8888).also { b -> android.graphics.Canvas(b).run { drawColor(0xFFF2C9A0.toInt()); drawCircle(650f, 200f, 120f, android.graphics.Paint().apply { color = 0xFFE07A3F.toInt() }); drawRect(0f, 420f, 900f, 600f, android.graphics.Paint().apply { color = 0xFF7FA37F.toInt() }) } }.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, file.outputStream())
        com.nmp90.mysimplediary.richtext.PhotoPictures.load(file.path, 1072 - 110); for (w in listOf(400, 800, 900, 1000, 1200)) com.nmp90.mysimplediary.richtext.PhotoPictures.load(file.path, w)
        picture("editor-photo", Views.take(3)) { EditorScreen(written, EditorActions(text = { "# Calm Sunday\nSlept in.\n\n![The path behind the park](photo:1)\n\n- [x] coffee with Ana\n\n![](photo:2)" }, photo = { if (it == "1") file.path else null })) }
    }
    @Test fun `not saved`() = picture("editor-stuck", Views.take(1)) { EditorScreen(written.copy(stuck = true), words(CALM_SUNDAY)) }
}

@Composable private fun Sheet(content: @Composable () -> Unit) = Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) { content() }

class TagsSheetPictureTest : PictureTest() { @Test fun tags() = picture("tags") { Sheet { TagsSheet(listOf("#walk", "#friends"), setOf("#friends"), listOf("#family", "#walk", "#work", "@Ana", "#sport", "@Peter", "#reading"), {}, { true }, {}) } } }
class EntrySheetPictureTest : PictureTest() {
    @Test fun menu() = picture("menu") { Sheet { EntrySheet(false, false, {}, {}, {}, {}, {}, {}) } }
    @Test fun `menu of an empty page`() = picture("menu-empty", Views.take(1)) { Sheet { EntrySheet(true, false, {}, {}, {}, {}, {}, {}) } }
}
class StartersScreenPictureTest : PictureTest() { @Test fun starters() = picture("starters") { StartersScreen(StartersState(questions = listOf("Did I drink enough water?")), {}, {}, {}, { _, _ -> }, { _, _ -> }) } }
class TemplatesSheetPictureTest : PictureTest() { @Test fun templates() = picture("templates", Views.take(3)) { TemplatesSheet(emptyList(), false) {} } }

class VersionsScreenPictureTest : PictureTest() {
    private fun at(h: Int, m: Int) = kotlinx.datetime.LocalDateTime(2026, 12, 13, h, m)
    private val state = VersionsState(monday, "# Calm Sunday\nSlept in and went for a long walk in the park. The city felt quiet for once.", at(21, 42), listOf(Version(1, at(21, 10), "# Calm Sunday\nSlept in and went for a long walk in the park. The city felt quiet for once. Coffee with Ana, and she told me about the new job in Plovdiv.", 13), Version(2, at(20, 55), "Slept in.", -14)))
    @Test fun versions() = picture("versions") { VersionsScreen(state, {}) {} }
    @Test fun none() = picture("versions-none", Views.take(1)) { VersionsScreen(state.copy(versions = emptyList()), {}) {} }
}
class PhotoSheetPictureTest : PictureTest() { @Test fun photo() = picture("photo") { Sheet { PhotoSheet("The path behind the park", {}, {}) } } }
class DaySheetPictureTest : PictureTest() { @Test fun day() = picture("day") { Sheet { DaySheet(sunday, monday, LocalTime(21, 10), {}, {}) } } }
