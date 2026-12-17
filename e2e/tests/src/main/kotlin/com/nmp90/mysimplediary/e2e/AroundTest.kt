package com.nmp90.mysimplediary.e2e

import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** What happens around the writing: reminders, the lock, and entries that were deleted. */
class AroundTest {
    @get:Rule val phone = Phone()
    private fun write(text: String) { phone.press("What happened today?"); phone.write(text); phone.press("Save"); phone.see("What happened today?") }
    @Before fun begin() { phone.fresh(); if (android.os.Build.VERSION.SDK_INT >= 33) phone.shell("pm grant $APP android.permission.POST_NOTIFICATIONS"); phone.open(); phone.press("Continue"); phone.see("What happened today?") }
    @After fun unlock() { phone.shell("locksettings clear --old 1234"); phone.shell("cmd notification cancel_all"); phone.device.pressHome() }

    /** In the list of the phone, not in the app, where the same words are shown as an example. */
    private val NUDGE = By.pkg("com.android.systemui").text("How was your day?")
    private fun minutesOfNow(): Int = phone.tell("now").let { (h, m) -> h * 60 + m }
    private operator fun String.component1() = substringBefore(':').toInt(); private operator fun String.component2() = substringAfter(':').substringBefore(':').toInt()
    /** The evening comes: the diary's clock goes to a minute or two before the hour, and the phone is told that the time has changed. */
    private fun until(minute: Int) { phone.moveClock((minute - 2 - minutesOfNow() + 24L * 60) % (24 * 60)) }
    private fun nudge(wait: Long = 240_000): Boolean { phone.device.openNotification(); val there = phone.device.wait(Until.hasObject(NUDGE), wait) == true; if (!there) phone.device.pressBack(); return there }

    @Test fun aReminderComesInItsTimeAndWriteOpensAnEntry() {
        phone.press("Settings"); phone.press("Reminders"); phone.press("Every evening"); until(21 * 60 + 30); assertThat(nudge(2_000)).isFalse(); phone.device.pressHome(); assertWithMessage("the reminder").that(nudge()).isTrue()
        phone.device.findObject(NUDGE).click(); phone.page(); phone.see("Save"); phone.back(); phone.back()
    }
    @Test fun afterAnEntryThereIsNoReminder() { write("писах"); phone.press("Settings"); phone.press("Reminders"); phone.press("Every evening"); until(21 * 60 + 30); phone.device.pressHome(); assertThat(nudge(180_000)).isFalse() }

    @Test fun theLockKeepsTheDiaryClosed() {
        write("тайна"); phone.press("Settings"); phone.press("App lock"); phone.see("Your phone has no lock yet. Set one in its settings first."); phone.shell("locksettings set-pin 1234")
        phone.press("App lock"); phone.pin("0000"); assertThat(phone.sees("How it looks")).isFalse(); phone.pin("1234"); phone.see("App lock"); phone.press("Journal"); phone.see("тайна")
        phone.stop(); phone.open(); phone.pin(null); assertThat(phone.sees("тайна")).isFalse(); phone.openAt("editor.api.ui.EditorKey", ""); assertThat(phone.device.hasObject(By.clazz("android.widget.EditText").pkg(APP))).isFalse()
        phone.pin("1234"); phone.see("Save"); phone.back(); phone.back(); phone.see("тайна")
    }

    @Test fun aFaceOnTheHomeScreenIsAnEntry() {
        val me = "$APP.tests"; phone.shell("appwidget grantbind --package $me --user 0"); fun home() { phone.device.pressHome(); phone.shell("am start -n $me/com.nmp90.mysimplediary.e2e.HomeScreen") }
        home(); assertThat(phone.device.wait(Until.hasObject(By.text("How are you feeling?")), 15_000)).isTrue(); phone.pressPicture("Good"); phone.seePicture("Good, chosen today"); assertThat(phone.tell("marks")).isEqualTo("feeling 4 ")
        phone.pressPicture("Bad"); phone.seePicture("Bad, chosen today"); assertThat(phone.tell("marks")).isEqualTo("feeling 2 "); phone.open(); phone.see("Feeling, bad")
    }
    /** The phone is carried to the other side of the world and nothing moves to another day. */
    @Test fun anotherZoneMovesNothing() {
        val before = phone.shell("getprop persist.sys.timezone"); write("преди пътя"); val was = phone.tell("notes")
        try { phone.shell("cmd time_zone_detector set_auto_detection_enabled false"); phone.shell("cmd alarm set-timezone Pacific/Auckland"); phone.stop(); phone.open(); phone.see("What happened today?"); assertThat(phone.tell("notes")).isEqualTo(was) } finally { phone.shell("cmd alarm set-timezone $before") }
    }

    @Test fun deletedEntriesWaitThirtyDays() {
        write("първа"); phone.press("първа"); phone.pressPicture("More"); phone.press("Delete entry"); phone.see("Entry deleted"); write("втора"); phone.press("втора"); phone.pressPicture("More"); phone.press("Delete entry"); phone.see("Entry deleted")
        phone.press("Settings"); phone.press("Export, recently deleted"); phone.press("Recently deleted"); phone.see("30 days left"); phone.press("Restore"); phone.back(); phone.back(); phone.press("Journal"); phone.see("втора"); assertThat(phone.sees("първа")).isFalse()
        phone.moveClock(30 * 24 * 60); phone.stop(); phone.open(); phone.press("Settings"); phone.press("Export, recently deleted"); phone.press("Recently deleted"); phone.see("Nothing is deleted."); assertThat(phone.tell("notes")).endsWith("втора")
    }
}
