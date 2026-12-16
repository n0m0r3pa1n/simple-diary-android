package com.nmp90.mysimplediary.e2e

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Faces: one press on something, and something of one's own from making to stopping. */
class TrackTest {
    @get:Rule val phone = Phone()
    private val marks get() = phone.tell("marks")
    @Before fun begin() { phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?") }

    @Test fun sleepIsMarkedWithAFaceAndWords() {
        phone.press("Sleep"); phone.see("How did you sleep?"); phone.press("Bad"); phone.page().text = "Станах в три"; phone.press("Save"); phone.see("Sleep, bad")
        assertThat(marks).isEqualTo("sleep 2 Станах в три"); phone.stop(); phone.open(); assertThat(marks).isEqualTo("sleep 2 Станах в три")
    }
    @Test fun somethingOfMyOwnKeepsItsEntriesAfterIStop() {
        phone.pressPicture("Choose what you keep track of"); phone.press("Make your own"); phone.page().text = "Guitar"; phone.pressPicture("Heart"); phone.press("Start tracking Guitar"); phone.see("Guitar: how was it?"); phone.back()
        val id = phone.tell("trackers").split("|").last(); phone.press("Guitar"); phone.see("Guitar: how was it?"); phone.press("Great"); phone.press("Save"); phone.see("Guitar, great"); assertThat(marks).isEqualTo("$id 5 ")
        phone.press("Settings"); phone.press("What you keep track of"); phone.pressPicture("Stop tracking Guitar"); phone.see("Guitar"); phone.back(); phone.see("Feeling, Sleep, Food"); phone.press("Journal"); phone.see("Guitar, great"); assertThat(marks).isEqualTo("$id 5 ")
    }
    @Test fun theFeelingIsPickedWhileWriting() { phone.openEditor(); phone.pressPicture("How was it?"); phone.press("Good"); phone.type("walk"); phone.press("Save"); phone.see("Feeling, good"); assertThat(marks.lowercase()).isEqualTo("feeling 4 walk") }
}
