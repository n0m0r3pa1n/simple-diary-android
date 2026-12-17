package com.nmp90.mysimplediary.e2e

import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

/** A photo from the phone's own picker, over a restart, and the second one that leads to Plus. */
class PhotoTest {
    @get:Rule val phone = Phone()
    private val notes get() = phone.tell("notes")

    @Test fun aPhotoStaysAndTheSecondAsksForPlus() {
        phone.hasAPhoto(); phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?"); phone.openEditor(); phone.type("walk"); phone.pressPicture("Photo"); phone.press("Choose one"); phone.chooseAPhoto()
        val end = System.currentTimeMillis() + PATIENCE; while ("](photo:" !in notes) { check(System.currentTimeMillis() < end) { "no photo in: $notes" }; Thread.sleep(150) }
        phone.pressPicture("Photo"); phone.see("One photo in each entry is free. More in the same entry come with Plus."); phone.pressPicture("Close"); phone.press("Save"); phone.see("What happened today?")
        val before = notes; assertThat(before.lowercase()).containsMatch("walk\n\n!\\[]\\(photo:[0-9a-f]+\\)"); phone.stop(); phone.open(); phone.openEditor(1); assertThat(notes).isEqualTo(before); assertThat(phone.page().visibleBounds.height()).isGreaterThan((178 * android.content.res.Resources.getSystem().displayMetrics.density).toInt())
    }
}
