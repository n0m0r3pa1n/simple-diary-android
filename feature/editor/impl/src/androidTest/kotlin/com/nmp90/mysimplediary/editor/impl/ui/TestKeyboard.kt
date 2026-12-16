package com.nmp90.mysimplediary.editor.impl.ui

import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.FrameLayout
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource
import java.io.FileInputStream

/** A keyboard without keys. The tests write with it through the same system path as any other keyboard. */
class TestKeyboard : InputMethodService() {
    override fun onCreate() { super.onCreate(); now = this }
    override fun onDestroy() { now = null; super.onDestroy() }
    override fun onCreateInputView(): View = FrameLayout(this).apply { addView(View(context), FrameLayout.LayoutParams(-1, 600)) }
    override fun onEvaluateFullscreenMode() = false
    companion object { @Volatile internal var now: TestKeyboard? = null }
}

/** Chooses it for all the tests of a class, because a phone needs time to change its keyboard, and gives the phone its own back. */
class KeyboardRule : ExternalResource() {
    private val ins = InstrumentationRegistry.getInstrumentation()
    private fun shell(command: String) = ins.uiAutomation.executeShellCommand(command).use { FileInputStream(it.fileDescriptor).readBytes().decodeToString().trim() }
    private var before = ""
    override fun before() { before = shell("settings get secure default_input_method"); val id = "${ins.context.packageName}/${TestKeyboard::class.java.name}"; shell("ime enable $id"); shell("ime set $id"); val end = SystemClock.uptimeMillis() + 10_000; while (TestKeyboard.now == null && SystemClock.uptimeMillis() < end) SystemClock.sleep(50) }
    override fun after() { if ('/' in before) shell("ime set $before") else shell("ime reset") }
    private val open: InputConnection? get() = TestKeyboard.now?.takeIf { it.currentInputStarted }?.currentInputConnection
    /** Asks for the keyboard again while the system is too busy to bring it. */
    fun until(ask: () -> Unit) { repeat(8) { val end = SystemClock.uptimeMillis() + 1_500; while (SystemClock.uptimeMillis() < end) { if (open != null) return; SystemClock.sleep(30) }; ask() } }
    /** Always the connection the system gave last, as a real keyboard would use. Not for the main thread. */
    val line: InputConnection get() { val end = SystemClock.uptimeMillis() + 5_000; while (true) { open?.let { return it }; check(SystemClock.uptimeMillis() < end) { "no keyboard connection" }; SystemClock.sleep(20) } }
}
