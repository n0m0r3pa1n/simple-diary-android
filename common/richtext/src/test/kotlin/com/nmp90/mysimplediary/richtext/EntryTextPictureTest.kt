package com.nmp90.mysimplediary.richtext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.checkAccessible
import com.nmp90.mysimplediary.uitesting.isHeading
import org.junit.Test

class EntryTextPictureTest : PictureTest() {
    @Test fun reading() = picture("entry") { Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp)) { EntryText(SAMPLE, photo = { _, w -> Box(Modifier.fillMaxWidth().height(60.dp).background(MaterialTheme.colorScheme.primaryContainer)) { androidx.compose.material3.Text(w) } }) } }
    @Test fun `on a dark backdrop in another font`() { val b = Backdrop.of("color:forest")!!; picture("entry-dark-paper", Views.take(1)) { BackdropPage(b) { EntryText(SAMPLE, Modifier.padding(16.dp), EntryFont.Handwritten, 19, Inks.on(b)) } } }
    @Test fun `a piece for a list`() = picture("entry-piece", Views.take(1)) { EntryText("# Ден\n" + "дълъг ред ".repeat(40) + "\n- хляб\n- мляко", Modifier.padding(16.dp), upTo = 3, rows = 2) }

    @Test fun `boxes are pressed and links are opened`() {
        val pressed = ArrayList<Int>(); val opened = ArrayList<String>()
        compose.setContent { Dressed { CompositionLocalProvider(LocalUriHandler provides object : UriHandler { override fun openUri(uri: String) { opened += uri } }) { Column { EntryText("# Ден\n- [x] хляб\n- [ ] *кафе*\nhttps://x.bg", onCheck = { pressed += it }) } } } }
        compose.checkAccessible(); compose.onNode(isHeading()).assertExists(); compose.onAllNodes(isToggleable()).run { assertCountEquals(2); onFirst().assertIsOn(); onLast().assertIsOff().performClick() }
        assertThat(pressed.map { Markdown.toggleCheck("# Ден\n- [x] хляб\n- [ ] *кафе*\nhttps://x.bg", it) }).containsExactly("# Ден\n- [x] хляб\n- [x] *кафе*\nhttps://x.bg")
        compose.onNodeWithText("https://x.bg").performClick(); assertThat(opened).containsExactly("https://x.bg")
    }
    @Test fun `a list that cannot be pressed still says what is done`() { compose.setContent { Dressed { Column { EntryText("- [x] хляб\n- [ ] кафе") } } }; compose.onAllNodes(isToggleable()).assertCountEquals(0); compose.onNode(hasStateDescription("Done")).assertExists(); compose.onNode(hasStateDescription("Not done")).assertExists(); compose.onAllNodesWithText("хляб").assertCountEquals(1) }
    @Test fun `nothing of the source is lost but the marks`() {
        val inks = Inks(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.White)
        assertThat(linesOf(SAMPLE, inks).filter { it.photo == null }.map { (it.number ?: "") + it.words.text }.filter(String::isNotBlank)).isEqualTo(Markdown.plain(SAMPLE).lines())
        val r = kotlin.random.Random(3); val bits = listOf("*", "**", "_", "~~", "# ", "- ", "- [ ] ", "> ", "1. ", "\n", " ", "ден", "🙂", "[а](https://x.bg)", "|", "![б](photo:1)")
        repeat(5_000) { val t = (0 until r.nextInt(12)).joinToString("") { bits[r.nextInt(bits.size)] }; assertThat(linesOf(t, inks)).hasSize(t.count { it == '\n' } + 1) }
    }

    private companion object {
        const val SAMPLE = "# Спокойна неделя\nСпах до късно и отидох на **дълга разходка** в парка. Беше *студено и ~~мокро~~ ясно*. Виж [снимките](https://x.bg) #разходка\n\n![Пътеката зад парка](photo:1)\n\n- [x] кафе с Ана\n- [ ] без екрани след 21:00, за да се наспя и да стана навреме\n\n## После\n- хляб\n- мляко и още нещо, което е толкова дълго, че не се събира\n1. първо\n2. второ\n\n> Градът най-сетне беше тих.\n\n| ден | час |\n2 * 3 = 6"
    }
}
