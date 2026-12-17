package com.nmp90.mysimplediary.e2e

import androidx.test.uiautomator.By
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.regex.Pattern

/** The diary belongs to the person: it can be taken out, and nothing written is lost. */
class OwnTest {
    @get:Rule val phone = Phone()
    @Before fun begin() { phone.fresh(); phone.shell("find /sdcard/Download -name my-diary-* -delete"); phone.open(); phone.press("Continue"); phone.see("What happened today?") }
    private fun write(text: String) { phone.press("What happened today?"); phone.write(text); phone.press("Save"); phone.see("What happened today?") }

    @Test fun theDiaryIsTakenOutAsFiles() {
        write("# Супа\nс @Ана"); write("изтрита"); phone.press("изтрита"); phone.pressPicture("More"); phone.press("Delete entry"); phone.see("Entry deleted"); phone.press("Settings"); phone.press("Export, recently deleted"); phone.press("Export 1 entry")
        // The system asks where to put it, and each Android asks in its own words.
        val save = By.text(Pattern.compile("(?i)save")); val end = System.currentTimeMillis() + 15_000; while (phone.device.findObject(save) == null) { check(System.currentTimeMillis() < end) { "nobody asks where: ${phone.words()}" }; Thread.sleep(200) }; phone.steady { phone.device.findObject(save).click() }
        phone.see("Your diary is in the file you chose."); val zip = phone.shell("ls /sdcard/Download").lines().first { it.startsWith("my-diary-") && it.endsWith(".zip") }; val names = phone.shell("unzip -l /sdcard/Download/$zip"); assertThat(names).containsMatch("diary/\\d{4}/\\d{4}-\\d{2}-\\d{2}\\.md"); val text = phone.shell("unzip -p /sdcard/Download/$zip"); assertThat(text).contains("# Супа\nс @Ана"); assertThat(text).doesNotContain("изтрита")
    }

    @Test fun anOlderVersionIsBroughtBackAndTakenBack() {
        write("първи текст"); phone.moveClock(60); phone.press("първи текст"); phone.write("втори текст"); phone.press("Save"); phone.see("втори текст"); phone.press("втори текст"); phone.pressPicture("More"); phone.press("Previous versions"); phone.see("първи текст"); phone.press("Restore this version"); assertThat(phone.written).isEqualTo("първи текст")
        phone.pressPicture("More"); phone.press("Previous versions"); phone.see("втори текст"); phone.press("Restore this version"); assertThat(phone.written).isEqualTo("втори текст"); phone.press("Save"); phone.see("втори текст")
    }
}
