package com.nmp90.mysimplediary.e2e

import android.util.Log
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test

/** A diary that has been lived with: a whole week, and years of entries. */
class LongTest {
    @get:Rule val phone = Phone()

    /** Seven days through every screen, as one person would use it, without a single surprise. */
    @Test fun aWeekWithTheDiary() {
        phone.fresh(); phone.open(); phone.press("Continue"); val faces = listOf("Good", "Bad", "Okay", "Great", "Awful", "Good", "Great")
        for (d in 0..6) {
            phone.see("What happened today?"); phone.press("What happened today?"); phone.write("# Ден ${d + 1}\nбягах #sport"); phone.press("Save"); phone.see("Ден ${d + 1}"); phone.press("Sleep"); phone.press(faces[d]); phone.press("Save"); phone.see("Sleep, ${faces[d].lowercase()}")
            if (d == 2) { phone.press("Calendar"); phone.press("Sleep"); phone.press("Journal") }
            if (d == 4) { phone.press("Settings"); phone.press("Theme"); phone.press("Rose"); phone.back(); phone.press("Journal") }
            phone.moveClock(24 * 60); if (d % 2 == 0) { phone.killInBackground(); phone.open() } else { phone.stop(); phone.open() }
        }
        phone.see("Yesterday"); phone.see("Ден 7"); assertThat(phone.tell("marks").split("|")).hasSize(7); phone.pressPicture("Search entries"); phone.write("бягах"); phone.see("7 entries")
    }

    /** The bounds are wide, because machines differ; the numbers are in the log under "Speed". */
    @Test fun fiveThousandEntriesAreNotFelt() {
        phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?"); phone.shell("am broadcast --receiver-foreground --include-stopped-packages -n $APP/com.nmp90.mysimplediary.app.TestRemote --ei fill 5000"); val end = System.currentTimeMillis() + 900_000
        while (phone.tell("count") != "5000") { check(System.currentTimeMillis() < end) { "only ${phone.tell("count")} entries" }; Thread.sleep(1_000) }
        val starts = List(4) { phone.stop(); Thread.sleep(800); phone.shell("am start -W -n $APP/com.nmp90.mysimplediary.app.DiaryActivity").substringAfter("TotalTime: ").substringBefore('\n').trim().toLong() }.sorted(); phone.see("What happened today?")
        phone.shell("dumpsys gfxinfo $APP reset"); val list = phone.device.findObject(By.pkg(APP).scrollable(true)); repeat(12) { list.fling(Direction.DOWN) }; val frames = phone.shell("dumpsys gfxinfo $APP"); val slow = Regex("Janky frames: \\d+ \\(([\\d.]+)%\\)").find(frames)?.groupValues?.get(1); val p90 = Regex("90th percentile: (\\d+)ms").find(frames)?.groupValues?.get(1)
        Log.i("Speed", "start with 5000 entries: ${starts[1]} ms (of $starts), scrolling: 90% of the frames within $p90 ms, $slow% late"); assertWithMessage("start").that(starts[1]).isLessThan(8_000); assertWithMessage("frames").that(p90!!.toInt()).isLessThan(600)
        phone.press("Calendar"); phone.see("Calendar"); phone.pressPicture("Search entries"); phone.write("разходка"); phone.see("The newest 200 entries")
    }
}
