package probe

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.inputmethod.InputConnection
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.random.Random

/** The same script for both editors, spoken through the InputConnection the way a keyboard does it. */
@RunWith(Parameterized::class)
class EditorTest(private val v: String) {
    companion object { @JvmStatic @Parameterized.Parameters(name = "{0}") fun v() = listOf("a", "b", "c") }

    private val ins = InstrumentationRegistry.getInstrumentation()
    private lateinit var ed: EditorHandle
    /** Always the connection the system gave last, as a real keyboard would use. Called off the main thread. */
    private val ic: InputConnection get() { val end = SystemClock.uptimeMillis() + 3000; while (true) { ProbeIme.it?.takeIf { it.currentInputStarted }?.currentInputConnection?.let { return it }; check(SystemClock.uptimeMillis() < end) { "no keyboard connection" }; SystemClock.sleep(20) } }
    @org.junit.Before fun probeKeyboard() {
        val id = "com.nmp90.editorprobe/probe.ProbeIme"
        for (c in listOf("ime enable $id", "ime set $id")) ins.uiAutomation.executeShellCommand(c).use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
    }
    private fun <T> ui(f: () -> T): T { var r: Result<T>? = null; ins.runOnMainSync { r = runCatching(f) }; return r!!.getOrThrow() }
    private fun settle() { repeat(3) { ins.waitForIdleSync(); SystemClock.sleep(20) } }
    private fun step(f: () -> Unit) { ui(f); settle() }
    private fun kb(f: () -> Unit) { f(); settle() }

    private fun open(text: String, at: Int = text.length, test: () -> Unit) {
        val i = Intent(ins.targetContext, MainActivity::class.java).putExtra("v", v).putExtra("text", text).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<MainActivity>(i).use { s ->
            s.onActivity { ed = it.editor }; SystemClock.sleep(250)
            step { ed.focus() }; step { ed.select(at) }; connect(); test()
        }
    }
    private fun connect() { settle(); ui { (ed.inputView.context.getSystemService(android.view.inputmethod.InputMethodManager::class.java)).showSoftInput(ed.inputView, 0) }; SystemClock.sleep(250); ic }
    /** One word the way Gboard sends it: the word grows as composing text and is committed with the space. */
    private fun word(w: String, end: String = " ") { for (i in 1..w.length) kb { ic.setComposingText(w.substring(0, i), 1) }; kb { ic.commitText(w + end, 1) } }
    private fun enter() = kb { ic.commitText("\n", 1) }
    private fun back() = kb { ic.deleteSurroundingText(1, 0) }
    private fun key(k: Int, meta: Int = 0) { for (a in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) { val t = SystemClock.uptimeMillis(); step { ed.inputView.dispatchKeyEvent(KeyEvent(t, t, a, k, 0, meta)) } } }
    private fun tap(x: Float, y: Float) { val t = SystemClock.uptimeMillis(); step { ed.inputView.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0)) }; step { ed.inputView.dispatchTouchEvent(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, x, y, 0)) }; SystemClock.sleep(350) }
    private fun same(text: String, at: Int = text.length) { assertEquals(text, ui { ed.text }); assertEquals("cursor", at, ui { ed.selStart }); assertEquals("cursor end", at, ui { ed.selEnd }) }

    @Test fun typesCyrillicWithComposing() = open("") { word("Здравей"); word("свят", "!"); same("Здравей свят!") }
    @Test fun composingInsideBold() = open("беше **тих** ден", 10) { word("а", ""); same("беше **тиха** ден", 11) }
    @Test fun keyboardRewritesWordBeforeHiddenMarks() = open("**тих** ден\nкраи", 16) {
        kb { ic.setComposingRegion(12, 16) }; kb { ic.commitText("край ", 1) }; same("**тих** ден\nкрай ")
    }
    @Test fun keyboardReadsRealText() = open("# Ден\n**тих** край") { assertEquals("**тих** край", ic.getTextBeforeCursor(12, 0).toString()) }
    @Test fun marksHideOffTheLine() = open("# Ден\n\n- [ ] хляб\nтук") {
        assertEquals(listOf("Ден", "", "☐ хляб", "тук"), ui { ed.visibleText() }.split('\n').map { it.trim() })
        step { ed.select(2) }; assertEquals("# Ден", ui { ed.visibleText() }.lines()[0])
    }
    @Test fun enterContinuesAndEndsList() = open("- хляб") { enter(); same("- хляб\n- "); word("мляко", ""); enter(); same("- хляб\n- мляко\n- "); enter(); same("- хляб\n- мляко\n") }
    @Test fun enterWhileComposing() = open("- ") { kb { ic.setComposingText("хляб", 1) }; kb { ic.finishComposingText() }; enter(); word("сол", ""); same("- хляб\n- сол") }
    @Test fun enterKeyContinuesChecklist() = open("- [x] кафе") { key(KeyEvent.KEYCODE_ENTER); same("- [x] кафе\n- [ ] ") }
    @Test fun enterInTheMiddle() = open("1. ябълки и круши", 9) { enter(); same("1. ябълки\n2.  и круши", 13) }
    @Test fun backspaceIsOneCharacter() = open("**тих**\n- ден", 8) { back(); same("**тих**- ден", 7); back(); same("**тих*- ден", 6) }
    @Test fun buttonsKeepTheCursorWhileTyping() = open("хляб", 2) {
        step { ed.apply(Markdown.togglePrefix(ed.text, ed.selStart, ed.selEnd, "- [ ] ")) }; same("- [ ] хляб", 8)
        step { ed.apply(Markdown.toggleWrap(ed.text, ed.selStart, ed.selEnd, "**")) }; same("- [ ] **хляб**", 10)
        connect(); kb { ic.commitText("а", 1) }; same("- [ ] **халяб**".replace("халяб", "хлаяб"), 11)
    }
    @Test fun undoRedo() = open("ден") {
        word(" тих", ""); SystemClock.sleep(50); step { ed.apply(Markdown.togglePrefix(ed.text, ed.selStart, ed.selEnd, "# ")) }; assertEquals("# ден тих", ui { ed.text })
        step { ed.undo() }; assertEquals("undo of the button", "ден тих", ui { ed.text }); repeat(6) { step { ed.undo() } }; assertEquals("undo of typing", "ден", ui { ed.text })
        repeat(7) { step { ed.redo() } }; assertEquals("redo", "# ден тих", ui { ed.text })
    }
    @Test fun undoAfterListContinues() = open("- а") { enter(); same("- а\n- "); repeat(3) { step { ed.undo() } }; assertEquals("- а", ui { ed.text }) }
    @Test fun checkboxTaps() = open("- [ ] хляб\n- [x] сол\n\nтук") {
        val r = ui { ed.rectOf(0) }!!; tap(r.left + 12, r.centerY()); assertEquals("- [x] хляб\n- [x] сол\n\nтук", ui { ed.text }); assertEquals("cursor stays", 25, ui { ed.selStart })
    }
    @Test fun tapOnTextLandsOnTheRightLetter() = open("ред\n\nимах **дълга** разходка\n\nтук") {
        val at = "ред\n\nимах **дълга** раз".length; val r = ui { ed.rectOf(at) }!!; tap(r.left + 2, r.centerY()); val got = ui { ed.selStart }
        assertTrue("landed at $got, wanted about $at", got in "ред\n\nимах **дълга** ".length.."ред\n\nимах **дълга** разходка".length)
    }
    @Test fun arrowsWalkEveryCharacter() = open("# Ден\n**тих** *край*\n![п](photo:1)\n- [ ] а", 0) {
        val n = ui { ed.text }.length; val seen = ArrayList<Int>(); var last = -1
        repeat(n + 5) { val c = ui { ed.selStart }; if (c != last) seen += c; last = c; key(KeyEvent.KEYCODE_DPAD_RIGHT) }
        assertEquals("reaches the end", n, ui { ed.selStart }); assertEquals("never goes back", seen.sorted(), seen)
    }
    @Test fun photoTakesSpaceAndTypingGoesOnBelow() = open("ден") {
        step { ed.apply(Markdown.insertPhoto(ed.text, ed.selStart, "9")) }; connect(); word("после", ""); same("ден\n\n![](photo:9)\n\nпосле")
        val d = ins.targetContext.resources.displayMetrics.density; val a = ui { ed.rectOf(0) }!!; val b = ui { ed.rectOf(ed.text.length - 5) }!!
        assertTrue("gap ${(b.top - a.bottom) / d}dp", (b.top - a.bottom) / d > 150)
    }
    @Test fun cutAcrossHiddenMarks() = open("# Ден\n**тих** край\n- а\n- б") { step { ed.select(2, 18) }; kb { ic.commitText("", 1) }; assertEquals("# \n- а\n- б".let { "# " + "# Ден\n**тих** край\n- а\n- б".substring(18) }, ui { ed.text }) }
    @Test fun survivesRotation() {
        val i = Intent(ins.targetContext, MainActivity::class.java).putExtra("v", v).putExtra("text", "# Ден\n- а").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<MainActivity>(i).use { s -> s.onActivity { ed = it.editor }; settle(); step { ed.focus() }; step { ed.select(9) }; connect(); word("бв", ""); s.recreate(); SystemClock.sleep(400); s.onActivity { ed = it.editor }; same("# Ден\n- абв", 11) }
    }
    /** A keyboard, a person and the buttons doing random things. The text must match a plain string that went through the same steps. */
    @Test fun randomSession() = open("# Ден\n\n**тих** край\n- [ ] а\n![п](photo:1)\n") {
        val r = Random(11); val sb = StringBuilder(ui { ed.text }); var cur = sb.length; val words = listOf("ден", "тихо", "**", "*", "- ", " ", "я", "🙂", "#")
        repeat(400) { k ->
            when (r.nextInt(6)) {
                0 -> { cur = r.nextInt(sb.length + 1); if (cur in 1 until sb.length && sb[cur - 1].isHighSurrogate()) cur--; ui { ed.select(cur) } }
                1, 2, 3 -> { val w = words[r.nextInt(words.size)]; ic.setComposingText(w, 1); ic.finishComposingText(); sb.insert(cur, w); cur += w.length }
                4 -> if (cur > 0) { val n = if (sb[cur - 1].isLowSurrogate()) 2 else 1; ic.deleteSurroundingText(n, 0); sb.delete(cur - n, cur); cur -= n }
                5 -> { val e = Markdown.togglePrefix(sb, cur, cur, "- [ ] "); ui { ed.apply(e) }; sb.setLength(0); sb.append(e.text); cur = e.selStart }
            }
            settle()
            assertEquals("step $k", sb.toString(), ui { ed.text }); assertEquals("cursor at step $k", cur, ui { ed.selStart })
        }
    }
}
