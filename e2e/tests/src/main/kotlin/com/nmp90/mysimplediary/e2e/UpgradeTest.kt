package com.nmp90.mysimplediary.e2e

import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** Scenario 1 in docs/IMPLEMENTATION.md: someone who has used the old app gets the new one, and everything is there. */
class UpgradeTest {
    @get:Rule val phone = Phone()
    private val today = LocalDate.now().toString()

    @Before fun theOldApp() { phone.shell("pm uninstall $APP"); phone.install("old-app-1.5.apk"); if (android.os.Build.VERSION.SDK_INT >= 33) phone.shell("pm grant $APP android.permission.POST_NOTIFICATIONS"); phone.open() }

    /** Written on the old screens, with the old buttons. The first entry is the empty one the old app makes each day. */
    private fun writeInTheOldApp() {
        phone.old("tv_note_preview").click(); phone.old("et_note_text").text = "# Стар ден\nс **получер** и 🏔️"; phone.old("btn_save").click(); phone.device.wait(Until.gone(By.res(APP, "et_note_text")), 5_000)
        phone.old("fab_add_note").click(); phone.device.wait(Until.hasObject(By.clazz("android.widget.EditText")), 5_000); phone.back(); phone.back()
        phone.stop()
    }
    private fun remindInTheOldApp() { phone.open(); phone.device.wait(Until.findObject(By.desc("More options")), 8_000).click(); phone.press("Settings"); phone.press("Enable daily notification"); phone.stop() }
    // The new package is put there by the runner, see e2e/run.sh.
    private fun update() = phone.shell("pm install -r /data/local/tmp/diary-new.apk").let { check("Success" in it) { it } }

    @Test fun everythingIsThereAfterTheUpdate() {
        writeInTheOldApp(); remindInTheOldApp(); update(); phone.open()
        phone.see("Choose your look"); phone.press("Continue"); phone.see("What happened today?")
        val notes = phone.tell("notes"); assertThat(notes).startsWith(today); assertThat(notes).endsWith("# Стар ден\nс **получер** и 🏔️"); assertThat(notes).doesNotContain("|")
        assertThat(phone.tell("reminder")).startsWith("true")
        // The icon that was on the home screen before still opens the diary.
        phone.stop(); phone.shell("am start -W -n $APP/com.nmp90.mysimplediary.MainActivity"); phone.see("What happened today?"); phone.see("Стар ден"); assertThat(phone.sees("Continue")).isFalse(); assertThat(phone.tell("notes")).isEqualTo(notes)
    }

    @Test fun anInterruptedUpdateLosesNothing() {
        writeInTheOldApp(); update()
        for (moment in listOf(20L, 80L, 160L, 250L, 400L, 700L)) { phone.openAndStopAfter(moment) }
        phone.open(); phone.see("Choose your look"); assertThat(phone.tell("notes")).contains("# Стар ден\nс **получер** и 🏔️")
    }
}
