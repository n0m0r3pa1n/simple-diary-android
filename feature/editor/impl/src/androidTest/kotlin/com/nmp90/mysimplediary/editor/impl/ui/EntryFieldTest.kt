package com.nmp90.mysimplediary.editor.impl.ui

import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.markdown.Markdown.Block
import com.nmp90.mysimplediary.markdown.Markdown.Mark
import com.nmp90.mysimplediary.uitesting.Dressed
import kotlinx.datetime.LocalDate
import org.junit.ClassRule
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

/** Writing as a keyboard, a finger and the buttons do it, on a real screen. */
class EntryFieldTest {
    companion object { @JvmField @ClassRule val keyboard = KeyboardRule() }
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val ins = InstrumentationRegistry.getInstrumentation()
    private val pen = Pen(); private var told = ""
    private val ed get() = pen.field!!
    private val ic get() = keyboard.line
    private fun <T> ui(f: () -> T): T { var r: Result<T>? = null; ins.runOnMainSync { r = runCatching(f) }; return r!!.getOrThrow() }
    private fun settle() { repeat(3) { ins.waitForIdleSync(); SystemClock.sleep(20) } }
    private fun step(f: () -> Unit) { ui(f); settle() }
    private fun kb(f: () -> Unit) { f(); settle() }

    private fun open(text: String, at: Int = text.length, source: Boolean = false, test: () -> Unit) {
        val day = LocalDate(2026, 12, 14); told = text
        compose.setContent { Dressed { if (source) SourceOnly(text, pen) { told = it } else EditorScreen(EditorState(day, day, blank = false), EditorActions(text = { text }, onText = { told = it }), pen) } }
        compose.waitForIdle(); step { ed.write() }; step { ed.setSelection(at) }; SystemClock.sleep(300); keyboard.until { ui { ed.clearFocus(); ed.write() }; settle(); ui { ed.setSelection(at) } }; ic; test()
        assertThat(told).isEqualTo(ui { ed.words }) // the screen always knows the newest words
    }
    /** One word the way Gboard sends it: the word grows as composing text and is committed with the space. */
    private fun word(w: String, end: String = " ") { for (i in 1..w.length) kb { ic.setComposingText(w.substring(0, i), 1) }; kb { ic.commitText(w + end, 1) } }
    private fun enter() = kb { ic.commitText("\n", 1) }
    private fun back() = kb { ic.deleteSurroundingText(1, 0) }
    private fun key(k: Int) { for (a in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) { val t = SystemClock.uptimeMillis(); step { ed.dispatchKeyEvent(KeyEvent(t, t, a, k, 0)) } } }
    private fun tap(x: Float, y: Float) { val t = SystemClock.uptimeMillis(); step { ed.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0)) }; step { ed.dispatchTouchEvent(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, x, y, 0)) }; SystemClock.sleep(350) }
    private fun at(offset: Int): Pair<Float, Float> = ui { val l = ed.layout; val line = l.getLineForOffset(offset); l.getPrimaryHorizontal(offset) + ed.paddingLeft to (l.getLineTop(line) + l.getLineBottom(line)) / 2f + ed.paddingTop }
    private fun same(text: String, at: Int = text.length) { val end = SystemClock.uptimeMillis() + 3_000; while (SystemClock.uptimeMillis() < end && ui { ed.words to ed.start } != text to at) SystemClock.sleep(30); assertThat(ui { ed.words }).isEqualTo(text); assertThat(ui { ed.start to ed.end }).isEqualTo(at to at) }

    @Test fun cyrillicWordByWord() = open("") { word("Здравей"); word("свят", "!"); same("Здравей свят!") }
    @Test fun aLetterInsideBold() = open("беше **тих** ден", 10) { word("а", ""); same("беше **тиха** ден", 11) }
    @Test fun theKeyboardCorrectsAWordAfterHiddenMarks() = open("**тих** ден\nкраи", 16) { kb { ic.setComposingRegion(12, 16) }; kb { ic.commitText("край ", 1) }; same("**тих** ден\nкрай ") }
    @Test fun theKeyboardReadsTheRealText() = open("# Ден\n**тих** край") { assertThat(ic.getTextBeforeCursor(12, 0).toString()).isEqualTo("**тих** край") }
    @Test fun marksAreSeenOnlyOnTheLineBeingWritten() = open("# Ден\n\n- [ ] хляб\n- сол\nтук") {
        assertThat(ui { ed.shown() }).isEqualTo("Ден\n\n☐ хляб\n• сол\nтук"); step { ed.setSelection(2) }; assertThat(ui { ed.shown() }).isEqualTo("# Ден\n\n☐ хляб\n• сол\nтук")
        step { ed.clearFocus() }; if (!ui { ed.isFocused }) assertThat(ui { ed.shown() }).isEqualTo("Ден\n\n☐ хляб\n• сол\nтук")
    }
    @Test fun enterGoesOnWithAListAndEndsIt() = open("- хляб") { enter(); same("- хляб\n- "); word("мляко", ""); enter(); same("- хляб\n- мляко\n- "); enter(); same("- хляб\n- мляко\n") }
    @Test fun enterInTheMiddleOfAWordBeingWritten() = open("- ") { kb { ic.setComposingText("хляб", 1) }; kb { ic.finishComposingText() }; enter(); word("сол", ""); same("- хляб\n- сол") }
    @Test fun theEnterKeyGoesOnWithAChecklist() = open("- [x] кафе") { key(KeyEvent.KEYCODE_ENTER); same("- [x] кафе\n- [ ] ") }
    @Test fun aNewLineMovesTheNumbersAfterIt() = open("1. ябълки\n2. круши", 9) { enter(); same("1. ябълки\n2. \n3. круши", 13) }
    @Test fun deletingTakesOneCharacter() = open("**тих**\n- ден", 8) { back(); same("**тих**- ден", 7); back(); same("**тих*- ден", 6) }
    @Test fun theButtonsKeepTheCursorInItsWord() = open("хляб", 2) {
        step { pen.block(Block.Check) }; same("- [ ] хляб", 8); step { pen.mark(Mark.Bold) }; same("- [ ] **хляб**", 10); assertThat(pen.shape).isEqualTo(Markdown.Shape(Block.Check, setOf(Mark.Bold)))
        kb { ic.commitText("а", 1) }; same("- [ ] **хлаяб**", 11); step { pen.mark(Mark.Bold) }; same("- [ ] хлаяб", 9); step { pen.block(Block.Check) }; same("хлаяб", 3)
    }
    @Test fun boldWordsAreWrittenBetweenTwoPresses() = open("беше ") { step { pen.mark(Mark.Bold) }; word("много"); word("тих", ""); step { pen.mark(Mark.Bold) }; word(" ден", ""); same("беше **много тих** ден"); step { pen.mark(Mark.Italic) }; same("беше **много тих** *ден*", 23) }
    @Test fun undoAndRedo() = open("ден") {
        fun undo() = step { ed.onTextContextMenuItem(android.R.id.undo) }
        fun redo() = step { ed.onTextContextMenuItem(android.R.id.redo) }
        word(" тих", ""); SystemClock.sleep(50); step { pen.block(Block.Heading) }; assertThat(ui { ed.words }).isEqualTo("# ден тих")
        undo(); assertThat(ui { ed.words }).isEqualTo("ден тих"); repeat(6) { undo() }; assertThat(ui { ed.words }).isEqualTo("ден"); repeat(7) { redo() }; assertThat(ui { ed.words }).isEqualTo("# ден тих")
    }
    @Test fun undoAfterAListWentOn() = open("- а") { enter(); same("- а\n- "); repeat(3) { step { ed.onTextContextMenuItem(android.R.id.undo) } }; assertThat(ui { ed.words }).isEqualTo("- а") }
    @Test fun aBoxIsPressedInTheText() = open("- [ ] хляб\n- [x] сол\n\nтук") { val (x, y) = at(0); tap(x + 12, y); assertThat(ui { ed.words }).isEqualTo("- [x] хляб\n- [x] сол\n\nтук"); assertThat(ui { ed.start }).isEqualTo(25) }
    @Test fun aTapLandsOnItsWord() = open("ред\n\nимах **дълга** разходка\n\nтук") { val (x, y) = at("ред\n\nимах **дълга** раз".length); tap(x + 2, y); assertThat(ui { ed.start }).isIn("ред\n\nимах **дълга** ".length.."ред\n\nимах **дълга** разходка".length) }
    @Test fun arrowsWalkThroughEverything() = open("# Ден\n**тих** *край*\n![п](photo:1)\n- [ ] а", 0) {
        val n = ui { ed.length() }; val seen = ArrayList<Int>(); var last = -1; repeat(n + 5) { val c = ui { ed.start }; if (c != last) seen += c; last = c; key(KeyEvent.KEYCODE_DPAD_RIGHT) }
        assertThat(ui { ed.start }).isEqualTo(n); assertThat(seen).isInOrder()
    }
    @Test fun aPhotoHasItsPlaceAndWritingGoesOnBelow() = open("ден") {
        step { ed.apply(Markdown.insertPhoto(ed.words, ed.start, "9")) }; word("после", ""); same("ден\n\n![](photo:9)\n\nпосле"); val d = ins.targetContext.resources.displayMetrics.density; assertThat((at(ui { ed.length() } - 5).second - at(0).second) / d).isGreaterThan(170f)
    }
    @Test fun wordsTypedBesideAPhotoGoOnTheirOwnLine() = open("ден\n\n![п](photo:1)") { word("още", ""); same("ден\n\n![п](photo:1)\nоще"); step { ed.setSelection(5) }; word("пред", ""); same("ден\n\nпред\n![п](photo:1)\nоще", 9) }
    @Test fun deletingIntoAPhotoTakesAllOfIt() = open("ден\n\n![п](photo:1)\n") { back(); same("ден\n\n![п](photo:1)"); back(); same("ден\n\n"); step { ed.onTextContextMenuItem(android.R.id.undo) }; word("х", "") ; assertThat(ui { ed.words }).contains("х") }
    @Test fun aSelectionThatEndsInAPhotoTakesItToo() = open("ден\n![п](photo:1)\nкрай") { step { ed.setSelection(1, 8) }; kb { ic.commitText("", 1) }; same("д\nкрай", 1) }
    @Test fun theCrossTakesThePhotoAwayAndThePhotoOpensItsWords() = open("ден\n\n![п](photo:1)\n\nкрай") { val pressed = ArrayList<Int>(); ui { ed.onPhoto = { pressed += it } }; val (x, y) = at(5); tap(x + 60, y); assertThat(pressed).containsExactly(5); val d = ins.targetContext.resources.displayMetrics.density; tap(ui { ed.width - ed.paddingRight } - 26 * d, ui { ed.paddingTop + ed.layout.getLineTop(2) } + (6 + 26) * d); same("ден\n\nкрай", 3) }
    @Test fun cuttingAcrossHiddenMarks() = open("# Ден\n**тих** край\n- а\n- б") { step { ed.setSelection(2, 18) }; kb { ic.commitText("", 1) }; same("# \n- а\n- б", 2) }
    @Test fun pastedTextLooksAsItShould() = open("а\n") { step { (ins.targetContext.getSystemService(android.content.ClipboardManager::class.java)).setPrimaryClip(android.content.ClipData.newHtmlText("x", "- [x] хляб\n**тих**\n", "<b>- [x] хляб</b><br>**тих**<br>")); ed.onTextContextMenuItem(android.R.id.pasteAsPlainText) }; same("а\n- [x] хляб\n**тих**\n"); assertThat(ui { ed.shown() }).isEqualTo("а\n☑ хляб\nтих\n") }
    @Test fun asMarkdownNothingIsHiddenAndTheButtonsWork() = open("# Ден\n- хляб\nтук", source = true) { assertThat(ui { ed.shown() }).isEqualTo("# Ден\n- хляб\nтук"); step { pen.block(Block.Bullet) }; enter(); word("сол", ""); same("# Ден\n- хляб\n- тук\n- сол"); assertThat(ui { ed.shown() }).isEqualTo(ui { ed.words }) }
    @Test fun tickingWithoutSeeing() = open("- [ ] хляб\nден", 8) {
        fun names() = ui { ed.createAccessibilityNodeInfo().actionList.mapNotNull { it.label?.toString() } }
        assertThat(names()).contains("Tick"); step { ed.performAccessibilityAction(com.nmp90.mysimplediary.editor.impl.R.id.entry_tick, null) }; same("- [x] хляб\nден", 8); assertThat(names()).contains("Take the tick off"); step { ed.setSelection(13) }; assertThat(names()).containsNoneOf("Tick", "Take the tick off")
    }
    @Test fun theLineBeingWrittenStaysAboveTheKeyboard() = open((1..80).joinToString("\n") { "ред $it" }) {
        word("край", ""); SystemClock.sleep(400); val place = IntArray(2); val (low, bottom) = ui { ed.getLocationOnScreen(place); place[1] + ed.paddingTop + ed.layout.getLineBottom(ed.layout.lineCount - 1) to (ed.parent as android.view.View).let { p -> IntArray(2).also(p::getLocationOnScreen)[1] + p.height } }
        assertThat(low).isAtMost(bottom)
    }

    /** From a letter to the finished frame, in the middle of 10 000 words. The bound is very wide, because machines differ; the numbers are in the log, and SameLookTest counts the work itself. */
    @Test fun aLongEntryIsWrittenWithoutWaiting() {
        val part = "Спах до късно и отидох на **дълга разходка** в парка, а после *кафе с Ана* и вкъщи.\n- [ ] задача\n- точка от списък\n\n"; val text = part.repeat(460); val middle = text.indexOf("парка", text.length / 2) + 5
        open(text, middle) {
            val took = List(40) { val t = System.nanoTime(); val done = java.util.concurrent.CountDownLatch(1); ui { ed.editableText.insert(ed.start, "а"); ed.postOnAnimation { ed.post { done.countDown() } } }; done.await(); SystemClock.sleep(20); (System.nanoTime() - t) / 1_000_000 - 20 }.drop(10).sorted()
            android.util.Log.i("EntryField", "a letter in ${text.split(' ').size} words: median ${took[15]} ms, worst ${took.last()} ms"); assertThat(took[15]).isLessThan(400)
        }
    }

    /** A keyboard, a person and the buttons doing random things. The text must match a plain string that went through the same steps. */
    @Test fun aRandomSitting() = open("# Ден\n\n**тих** край\n- [ ] а\n") {
        val r = Random(11); val sb = StringBuilder(ui { ed.words }); var cur = sb.length; val words = listOf("ден", "тихо", "**", "*", "- ", " ", "я", "🙂", "#", "_", "](https://x.bg)", "[", "|")
        repeat(250) { k ->
            when (r.nextInt(7)) {
                0 -> { cur = r.nextInt(sb.length + 1); if (cur in 1 until sb.length && sb[cur - 1].isHighSurrogate()) cur--; ui { ed.setSelection(cur) } }
                1, 2, 3 -> { val w = words[r.nextInt(words.size)]; ic.setComposingText(w, 1); ic.finishComposingText(); sb.insert(cur, w); cur += w.length }
                4 -> if (cur > 0) { val n = if (sb[cur - 1].isLowSurrogate()) 2 else 1; ic.deleteSurroundingText(n, 0); sb.delete(cur - n, cur); cur -= n }
                5 -> { val b = Block.entries[r.nextInt(5)]; val e = Markdown.toggle(sb, cur, cur, b); ui { pen.block(b) }; sb.setLength(0); sb.append(e.text); cur = e.selStart }
                6 -> { val m = Mark.entries[r.nextInt(2)]; val e = Markdown.toggle(sb, cur, cur, m); ui { pen.mark(m) }; sb.setLength(0); sb.append(e.text); cur = e.selStart }
            }
            settle(); assertWithMessage("step $k").that(ui { ed.words }).isEqualTo(sb.toString()); assertWithMessage("cursor at step $k").that(ui { ed.start }).isEqualTo(cur)
        }
    }
}

@androidx.compose.runtime.Composable private fun SourceOnly(text: String, pen: Pen, onText: (String) -> Unit) = WordsField({ text }, onText, pen, com.nmp90.mysimplediary.richtext.EntryFont.Friendly, 17, com.nmp90.mysimplediary.richtext.Inks.on(null), true, true)
