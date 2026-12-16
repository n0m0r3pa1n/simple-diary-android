package com.nmp90.mysimplediary.e2e

import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import java.util.regex.Pattern

/** A photo from the phone's own picker, over a restart, and the second one that leads to Plus. */
class PhotoTest {
    @get:Rule val phone = Phone()
    private val notes get() = phone.tell("notes")

    /** A picture of the screen is as good a photo as any. */
    private fun aPhotoOnThePhone() { phone.shell("mkdir -p /sdcard/Pictures"); phone.shell("screencap -p /sdcard/Pictures/diary-test.png"); phone.shell("am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/diary-test.png"); phone.shell("content call --uri content://media --method scan_volume --arg external_primary"); Thread.sleep(1_500) }
    /** The picker is a part of the system and looks different on each Android. */
    private fun chooseTheFirst() {
        val photo = By.desc(Pattern.compile("(?is)(photo|image|media item).*(taken|selected|on ).*")); val file = By.desc(Pattern.compile("diary-test.*"))
        val end = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < end) {
            (phone.device.findObject(photo) ?: phone.device.findObject(file) ?: phone.device.findObject(By.res(Pattern.compile(".*:id/icon_thumbnail"))))?.let { it.click(); phone.device.waitForIdle(); (phone.device.wait(Until.findObject(By.text(Pattern.compile("(?i)done|add.*"))), 1_000))?.click(); return }
            Thread.sleep(200)
        }
        error("no photo to choose: ${phone.device.findObjects(By.desc(Pattern.compile("(?s).+"))).map { it.contentDescription }} ${phone.device.findObjects(By.text(Pattern.compile("(?s).+"))).map { it.text }}")
    }

    @Test fun aPhotoStaysAndTheSecondAsksForPlus() {
        aPhotoOnThePhone(); phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?"); phone.openEditor(); phone.type("walk"); phone.pressPicture("Photo"); phone.press("Choose one"); chooseTheFirst()
        val end = System.currentTimeMillis() + 10_000; while ("](photo:" !in notes) { check(System.currentTimeMillis() < end) { "no photo in: $notes" }; Thread.sleep(150) }
        phone.pressPicture("Photo"); phone.see("A part of Diary Plus"); phone.press("All right"); phone.press("Save"); phone.see("What happened today?")
        val before = notes; assertThat(before.lowercase()).containsMatch("walk\n\n!\\[]\\(photo:[0-9a-f]+\\)"); phone.stop(); phone.open(); phone.openEditor(1); assertThat(notes).isEqualTo(before); assertThat(phone.page().visibleBounds.height()).isGreaterThan((178 * android.content.res.Resources.getSystem().displayMetrics.density).toInt())
    }
}
