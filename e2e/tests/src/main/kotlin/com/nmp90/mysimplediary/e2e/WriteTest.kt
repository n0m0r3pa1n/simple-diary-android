package com.nmp90.mysimplediary.e2e

import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Writing an entry. The editor is opened as the widget opens it; from the journal it is opened in DiaryTest. */
class WriteTest {
    @get:Rule val phone = Phone()
    /** In small letters, because the keyboard sometimes makes the first one large. */
    private val notes get() = phone.tell("notes").lowercase()
    private val page get() = phone.written.lowercase()
    private fun waitFor(text: String) { val end = System.currentTimeMillis() + 5_000; while (text !in notes) { check(System.currentTimeMillis() < end) { "\"$text\" is not in: $notes" }; Thread.sleep(100) } }
    private fun waitForPage(text: String) { val end = System.currentTimeMillis() + 5_000; while (page != text) { check(System.currentTimeMillis() < end) { "the page says: ${phone.page().text}" }; Thread.sleep(80) } }
    @Before fun begin() { phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?") }

    @Test fun nothingIsLostWhenTheSystemClosesTheApp() {
        phone.openEditor(); phone.type("first words"); phone.killInBackground(); assertThat(notes).endsWith("first words")
        phone.open(); assertThat(page).isEqualTo("first words"); phone.page().click(); phone.device.pressKeyCode(android.view.KeyEvent.KEYCODE_MOVE_END); phone.type(" and more"); phone.press("Save"); phone.see("What happened today?"); assertThat(notes).endsWith("first words and more"); assertThat(notes).doesNotContain("|")
    }
    @Test fun nothingIsLostWhenTheBatteryDies() { phone.openEditor(); phone.type("almost"); Thread.sleep(1_500); phone.stop(); phone.open(); assertThat(notes).endsWith("almost") }
    @Test fun aListIsWrittenWithTheButtonsAndLastsARestart() {
        phone.openEditor(); phone.pressPicture("Checklist"); waitForPage("- [ ] "); phone.type("bread"); phone.enter(); waitForPage("- [ ] bread\n- [ ] "); phone.type("milk"); phone.press("Save"); phone.see("What happened today?"); assertThat(notes).endsWith("- [ ] bread\n- [ ] milk")
        phone.stop(); phone.open(); phone.openEditor(1); val page = phone.page(); val line = page.visibleBounds; phone.device.click(line.left + line.width() / 12, line.top + (14 * android.content.res.Resources.getSystem().displayMetrics.density).toInt()); waitFor("- [x] bread\n- [ ] milk")
    }
    @Test fun bulgarianWordsTagsAndABackground() {
        phone.openEditor(); phone.write("Днес беше **тихо** с @Ана"); waitFor("тихо"); phone.see("@Ана"); phone.pressPicture("More"); phone.press("Background"); phone.pressPicture("Mint"); phone.press("Apply"); phone.see("@Ана"); assertThat(page).isEqualTo("днес беше **тихо** с @ана")
        phone.press("Save"); phone.see("What happened today?"); assertThat(notes).endsWith("днес беше **тихо** с @ана")
    }
    @Test fun aDeletedEntryComesBackWithUndo() { phone.openEditor(); phone.type("keep me"); phone.pressPicture("More"); phone.press("Delete entry"); phone.see("Entry deleted"); phone.press("Undo"); waitFor("keep me"); phone.see("What happened today?") }
    @Test fun anEmptyPageLeavesNothingAndItsQuestionCanBeTurnedOff() {
        phone.openEditor(); assertThat(phone.device.wait(Until.hasObject(By.desc("Another question")), 5_000)).isTrue(); phone.press("Save"); phone.see("What happened today?"); assertThat(notes).isEmpty()
        phone.press("Settings"); phone.press("For an empty page"); phone.press("Ask me a question"); phone.openEditor(); phone.see("Save"); assertThat(phone.device.hasObject(By.desc("Another question"))).isFalse()
    }
}
