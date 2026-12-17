package com.nmp90.mysimplediary.e2e

import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.util.regex.Pattern

const val APP = "com.nmp90.mysimplediary.e2e"
/** How long something may take to come. A machine without a graphics card is many times slower than a phone; what comes sooner is not waited for. */
const val PATIENCE = 25_000L
private const val UNREADABLE = "This photo could not be opened. Try another one."

/** The phone in a person's hand. It knows only what is on the screen. A failed test leaves a picture and the screen's text. */
class Phone : TestWatcher() {
    private val ins = InstrumentationRegistry.getInstrumentation()
    val device: UiDevice = UiDevice.getInstance(ins)
    fun shell(command: String): String = device.executeShellCommand(command).trim()

    override fun starting(description: Description) { device.wakeUp(); shell("wm dismiss-keyguard"); shell("settings put global hide_error_dialogs 1"); shell("settings put secure show_ime_with_hard_keyboard 1"); language("en-US") }
    override fun failed(e: Throwable, description: Description) { val at = "/sdcard/Download/e2e-${description.methodName}"; shell("screencap -p $at.png"); runCatching { java.io.ByteArrayOutputStream().also(device::dumpWindowHierarchy).toString().chunked(3_500).forEach { android.util.Log.i("Seen", it) } } }

    /** A phone that has never had the app. */
    fun fresh() {
        shell("pm clear $APP")
        // Android keeps the icon a test before this one has chosen. The app puts its own back when it is left, which closes it, so that happens here and not in the middle of the test.
        if (!launcher().endsWith("MainActivity")) { open(); device.pressHome(); until("the icon did not come back") { launcher().endsWith("MainActivity") }; shell("pm clear $APP") }
    }
    /** What the icon on the home screen leads to. */
    fun launcher(): String = shell("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER $APP").lines().last()
    /** Opened by the shell, as the launcher would: a test has no window of its own, and newer Androids stop such a process from opening apps. */
    fun open() {
        val entry = launcher()
        val said = shell("am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $entry")
        if (device.wait(Until.hasObject(By.pkg(APP).depth(0)), 15_000)) return
        // A slow machine may put "System UI isn't responding" in front. That is about the phone and not about the app.
        shell("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS"); device.findObject(By.text("Wait"))?.click(); shell("am start -n $entry")
        check(device.wait(Until.hasObject(By.pkg(APP).depth(0)), 30_000)) { "the app did not open: $said\nin front: ${shell("dumpsys window displays").lines().filter { "mCurrentFocus" in it || "mFocusedApp" in it }}\non the screen: ${device.findObjects(By.text(Pattern.compile("(?s).+"))).map { it.text }}" }
    }
    /** The editor, as a notification or the widget would open it. Without a [note] it is a new entry. */
    fun openEditor(note: Long? = null) { openAt("editor.api.ui.EditorKey", if (note == null) "" else "\"note\":$note"); page(); if (note == null) keyboard() }
    /** Any screen, by its address. */
    fun openAt(key: String, value: String) { shell("am start -n $APP/com.nmp90.mysimplediary.app.DiaryActivity --es diary.open {\"name\":\"com.nmp90.mysimplediary.$key\",\"value\":{$value}}") }
    /** A person waits for the keyboard to come up before pressing the buttons above it. */
    private fun keyboard() { until("no keyboard") { "mInputShown=true" in shell("dumpsys input_method") }; device.waitForIdle(); android.os.SystemClock.sleep(600) }
    private fun until(why: String, true_: () -> Boolean) { val end = android.os.SystemClock.uptimeMillis() + PATIENCE; while (!true_()) { check(android.os.SystemClock.uptimeMillis() < end) { "$why; the screen says ${words()}" }; android.os.SystemClock.sleep(80) } }
    /** Where the entry is written. */
    fun page(): UiObject2 = device.wait(Until.findObject(By.clazz("android.widget.EditText")), PATIENCE) ?: error("no page to write on; the screen says ${words()}")
    /** With keys, as the person's keyboard does it, until the words are seen on the page. Only Latin letters; the keyboard may make the first one large. */
    fun type(text: String) { page(); device.wait(Until.hasObject(By.clazz("android.widget.EditText").focused(true)), 5_000); shell("input text ${text.replace(" ", "%s")}"); until("\"$text\" did not reach the page") { written.contains(text, ignoreCase = true) } }
    fun enter() { device.pressEnter() }

    /** The battery dies, or the person is impatient. */
    fun openAndStopAfter(millis: Long) { shell("am start -n $APP/com.nmp90.mysimplediary.app.DiaryActivity"); android.os.SystemClock.sleep(millis); stop() }
    /** As the system does when it needs memory: no goodbye. */
    fun killInBackground() { device.pressHome(); device.waitForIdle(); device.wait(Until.gone(By.pkg(APP).depth(0)), 5_000); shell("am kill $APP"); check(shell("pidof $APP").isEmpty()) { "still running" } }
    fun stop() { shell("am force-stop $APP") }
    fun language(tag: String) { if (android.os.Build.VERSION.SDK_INT >= 33) shell("cmd locale set-app-locales $APP --locales $tag") }
    fun moveClock(minutes: Long): String = shell("am broadcast --include-stopped-packages -n $APP/com.nmp90.mysimplediary.app.TestRemote --el minutes $minutes").substringAfter("data=\"").substringBefore('"')

    /** Two months of entries with a pattern in them; see TestRemote. */
    fun sixtyDays() { shell("am broadcast --receiver-foreground --include-stopped-packages -n $APP/com.nmp90.mysimplediary.app.TestRemote --ez sixty true"); until("the days did not come") { tell("count") == "121" } }
    /** Buys Plus from the settings and comes back to them. */
    fun plus() { shop("yes"); press("Settings"); press("Diary Plus"); press("Start free trial"); press("Back to my diary") }
    /** A file from the shared folders, as it is. */
    fun bytes(path: String): ByteArray = ParcelFileDescriptor.AutoCloseInputStream(ins.uiAutomation.executeShellCommand("cat $path")).use { it.readBytes() }
    val files: java.io.File get() = ins.context.cacheDir.apply { mkdirs() }
    /** Says yes to where the system wants to put a file. Each Android asks in its own words. */
    fun saveFile() { val save = By.text(Pattern.compile("(?i)save")).pkg(Pattern.compile(".*documentsui")); until("nobody asks where") { device.findObject(save) != null }; steady { device.findObject(save).click() }; device.waitForIdle() }

    /** How the shop of the test build behaves from now on; see TestShop. */
    fun shop(what: String) { shell("am broadcast --include-stopped-packages -n $APP/com.nmp90.mysimplediary.app.TestRemote --es shop $what"); device.waitForIdle() }

    /** A voice beside the phone; see TestEar. "silence", "offline" and "broken" are not words but what happens. */
    fun say(words: String) { shell("am broadcast --include-stopped-packages -n $APP/com.nmp90.mysimplediary.app.TestRemote --es say ${words.replace(' ', '_')}"); device.waitForIdle() }
    /** The system asks whether the app may use something, in the words of each Android. */
    fun allow(yes: Boolean) { val answer = By.text(Pattern.compile(if (yes) "(?i)while using the app|allow" else "(?i)don.t allow|deny")).clickable(true); until("the phone does not ask") { device.findObject(answer) != null }; steady { device.findObject(answer).click() }; device.waitForIdle() }

    /** What happens with Google Drive from now on; see TestDrive. */
    fun drive(what: String) { shell("am broadcast --include-stopped-packages -n $APP/com.nmp90.mysimplediary.app.TestRemote --es drive $what"); device.waitForIdle() }
    /** Another phone with the same Google account: the app is as new, and only what is in Drive is still there. */
    fun another() { stop(); drive("another"); stop(); check(tell("notes").isEmpty()) { "the other phone is not new" }; stop() }
    /** The fields on the screen, from the first. */
    fun fill(vararg texts: String) { for ((i, t) in texts.withIndex()) steady { until("no field ${i + 1}") { device.findObjects(By.clazz("android.widget.EditText")).size > i }; device.findObjects(By.clazz("android.widget.EditText"))[i].text = t }; device.waitForIdle() }

    /** A picture of the screen is as good a photo as any. */
    fun hasAPhoto() { shell("screencap -p /sdcard/Download/diary-test.png"); shell("am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Download/diary-test.png"); shell("content call --uri content://media --method scan_volume --arg external_primary"); android.os.SystemClock.sleep(1_500) }
    /** The picker is a part of the system and looks different on each Android. */
    fun chooseAPhoto() {
        // The picker may still show a picture that is already gone from the phone. Then the app says so, and the person takes another.
        repeat(4) { pickAPhoto(); until("the photo did not come") { sees("Add a photo").not() || sees(UNREADABLE) }; if (!sees(UNREADABLE)) return; press("Choose one") }; error("no photo could be opened")
    }
    private fun pickAPhoto() {
        val photo = By.desc(Pattern.compile("(?is)(photo|image|media item).*(taken|selected|on ).*")); val file = By.desc(Pattern.compile("diary-test.*")); val end = android.os.SystemClock.uptimeMillis() + 15_000
        while (android.os.SystemClock.uptimeMillis() < end) {
            val there = device.findObject(photo) ?: device.findObject(file) ?: device.findObject(By.res(Pattern.compile(".*:id/icon_thumbnail")))
            // The list may still be filling while it is touched.
            if (there != null && runCatching { there.click() }.isSuccess) { device.waitForIdle(); runCatching { device.wait(Until.findObject(By.text(Pattern.compile("(?i)done|add.*"))), 1_000)?.click() }; return }
            android.os.SystemClock.sleep(200)
        }
        error("no photo to choose: ${device.findObjects(By.desc(Pattern.compile("(?s).+"))).map { it.contentDescription }} ${device.findObjects(By.text(Pattern.compile("(?s).+"))).map { it.text }}")
    }

    /** What the app knows about something that has no screen yet. */
    fun tell(what: String): String = shell("am broadcast --include-stopped-packages -n $APP/com.nmp90.mysimplediary.app.TestRemote --es tell $what").substringAfter("data=\"").substringBeforeLast('"')
    /** A part of the old app, by its name in the old code. */
    fun old(id: String): UiObject2 = device.wait(Until.findObject(By.res(APP, id)), PATIENCE) ?: error("the old app has no $id on the screen")

    fun see(text: String): UiObject2 = find(text) ?: error("\"$text\" is not on the screen, which says ${words()}")
    fun seePart(text: String) = until("nothing with \"$text\"") { device.hasObject(By.textContains(text)) }
    fun sees(text: String): Boolean = device.hasObject(By.text(text))
    fun press(text: String) { steady { see(text).click() }; device.waitForIdle() }
    /** The screen may be drawn anew between finding something and touching it. Then one looks again, as the eye does. */
    fun <T> steady(act: () -> T): T { repeat(4) { try { return act() } catch (_: StaleObjectException) { android.os.SystemClock.sleep(150) } }; return act() }
    /** A picture or an icon, by what it is called for those who do not see it. */
    fun pressPicture(name: String) { steady { (device.wait(Until.findObject(By.desc(name)), PATIENCE) ?: error("no picture \"$name\"")).click() }; device.waitForIdle() }
    /** Waits until the page says exactly this. */
    fun reads(text: String) = until("the page does not say \"$text\"") { written == text }
    /** What is written on the page now. */
    val written: String get() = steady { page().text.orEmpty() }
    fun write(text: String) = steady { page().text = text }
    /** The phone's own window that asks for its PIN. Without a [code] it is only waited for. */
    fun pin(code: String?) {
        val window = Until.hasObject(By.text(Pattern.compile("Switch the lock on|Open your diary")))
        // It comes by itself. If something has pushed it away, the person presses the finger on the door.
        if (device.wait(window, 5_000) != true) device.findObject(By.desc("Unlock"))?.click()
        check(device.wait(window, 10_000)) { "the phone does not ask; the screen says ${device.findObjects(By.text(Pattern.compile("(?s).+"))).map { it.text }}" }
        android.os.SystemClock.sleep(800); if (code != null) { shell("input text $code"); device.pressEnter(); android.os.SystemClock.sleep(1_500) }
    }
    fun seePicture(name: String, within: Long = PATIENCE): UiObject2 = device.wait(Until.findObject(By.desc(name)), within) ?: error("no picture \"$name\" among ${device.findObjects(By.pkg(APP).desc(Pattern.compile("(?s).+"))).map { it.contentDescription }}")
    fun back() { device.pressBack(); device.waitForIdle() }

    /** Waits, and looks further down the page when there is more. */
    private fun find(text: String): UiObject2? {
        device.wait(Until.findObject(By.text(text)), 8_000)?.let { return it }
        device.findObject(By.pkg(APP).scrollable(true))?.let { it.setGestureMargin(it.visibleBounds.height() / 6); it.scrollUntil(Direction.DOWN, Until.hasObject(By.text(text))) }
        return device.wait(Until.findObject(By.text(text)), PATIENCE - 8_000)
    }
    fun words(): List<String> = device.findObjects(By.pkg(APP).text(Pattern.compile("(?s).+"))).mapNotNull { runCatching { it.text }.getOrNull() }

    /** Puts a file that the tests carry with them among the person's downloads. */
    fun download(asset: String, name: String) {
        val bytes = ins.context.assets.open(asset).use { it.readBytes() }; shell("rm -f /sdcard/Download/$name"); val (out, into) = ins.uiAutomation.executeShellCommandRw("dd of=/sdcard/Download/$name").let { it[0] to it[1] }
        ParcelFileDescriptor.AutoCloseOutputStream(into).use { it.write(bytes) }; ParcelFileDescriptor.AutoCloseInputStream(out).use { it.readBytes() }; shell("content call --uri content://media --method scan_volume --arg external_primary"); android.os.SystemClock.sleep(1_000)
    }
    /** Finds it in the phone's own list of files, which looks different on each Android. */
    fun chooseFile(name: String) {
        val file = By.text(name); if (device.wait(Until.hasObject(file), 6_000) != true) { device.wait(Until.findObject(By.desc(Pattern.compile("(?i)show roots"))), 4_000)?.click(); device.wait(Until.findObject(By.text(Pattern.compile("(?i)downloads?"))), 4_000)?.click() }
        steady { (device.wait(Until.findObject(file), PATIENCE) ?: error("no $name among ${device.findObjects(By.text(Pattern.compile("(?s).+"))).map { it.text }}")).click() }; device.waitForIdle()
    }

    /** Installs a package that the tests carry with them. */
    fun install(asset: String) {
        val bytes = ins.context.assets.open(asset).use { it.readBytes() }
        val (out, into) = ins.uiAutomation.executeShellCommandRw("pm install -r -d -S ${bytes.size}").let { it[0] to it[1] }
        ParcelFileDescriptor.AutoCloseOutputStream(into).use { it.write(bytes) }
        val said = ParcelFileDescriptor.AutoCloseInputStream(out).use { it.readBytes().decodeToString() }
        check("Success" in said) { "pm install said $said" }
    }
}
