package com.nmp90.mysimplediary.e2e

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Plus opens what was locked, and when it ends nothing that was made is taken away. */
class PlusTest {
    @get:Rule val phone = Phone()
    private val notes get() = phone.tell("notes")
    @Before fun begin() { phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?") }
    private fun photos(n: Int) { val end = System.currentTimeMillis() + PATIENCE; while (Regex("]\\(photo:").findAll(notes).count() != n) { check(System.currentTimeMillis() < end) { "not $n photos in: $notes" }; Thread.sleep(150) } }
    private fun addPhoto() { phone.pressPicture("Photo"); phone.press("Choose one"); phone.chooseAPhoto() }

    @Test fun fromTheSecondPhotoToPlusAndBack() {
        phone.hasAPhoto(); phone.openEditor(); phone.type("walk"); addPhoto(); photos(1); phone.pressPicture("Photo"); phone.see("One photo in each entry is free. More in the same entry come with Plus."); phone.see("7 days free, then €19.99 a year")
        phone.shop("cancel"); phone.press("Start free trial"); phone.see("Start free trial")
        phone.shop("later"); phone.press("Start free trial"); phone.see("Google Play is waiting for your payment. Plus opens by itself when it arrives.")
        phone.shop("paid"); phone.see("It is yours. Thank you."); phone.press("Back to my diary"); addPhoto(); photos(2); phone.press("Save"); phone.see("What happened today?")
    }

    @Test fun whatWasBoughtOnAnotherPhoneIsFound() {
        phone.shop("offline"); phone.press("Settings"); phone.press("Restore purchase"); phone.see("The prices come from Google Play, and it cannot be reached now. Check your internet."); phone.shop("online"); phone.press("Restore purchase"); phone.see("Nothing bought was found on this Google account.")
        phone.shop("owned"); phone.press("Restore purchase"); phone.see("It is yours. Thank you."); phone.press("Back to my diary"); phone.see("Yours, thank you"); assertThat(phone.sees("Restore purchase")).isFalse()
        // Plus is there without internet too, also after a restart.
        phone.shop("offline"); phone.stop(); phone.open(); phone.press("Settings"); phone.press("Where your house is"); phone.pressPicture("Forest lake"); phone.press("Live here"); phone.see("Forest lake")
    }

    @Test fun aDiaryThatLooksLikeTheirs() {
        phone.hasAPhoto(); phone.download("letters.ttf", "Letters.ttf"); phone.shop("yes"); phone.press("Settings"); phone.press("Diary Plus"); phone.press("Start free trial"); phone.press("Back to my diary")
        phone.press("Where your house is"); phone.pressPicture("Winter"); phone.press("Live here"); phone.see("Winter"); phone.press("App icon"); phone.pressPicture("Cat"); phone.press("Use this one"); phone.see("Cat")
        phone.press("Font"); phone.press("Add your own font"); phone.chooseFile("Letters.ttf"); phone.seePicture("Letters"); phone.press("Apply"); phone.see("Letters, size 17")
        phone.press("Journal"); phone.openEditor(); phone.type("snow"); phone.pressPicture("More"); phone.press("Background"); phone.press("Your own photo"); phone.press("Choose one"); phone.chooseAPhoto(); phone.see("Made a little calmer where you write, so that the words are easy to read"); phone.press("Apply"); phone.see("Save"); phone.press("Save"); phone.see("What happened today?")
        assertThat(phone.tell("looks")).containsMatch("photo:[0-9a-f]+:(dark|light):[0-9a-f]{6}:\\d+")
        // The new icon is the one that opens the diary, and everything is there after a restart.
        phone.device.pressHome(); val end = System.currentTimeMillis() + PATIENCE; while (!phone.launcher().endsWith("icon.Cat")) { check(System.currentTimeMillis() < end) { "the icon is ${phone.launcher()}" }; Thread.sleep(200) }; phone.stop(); phone.open(); phone.press("Settings"); phone.see("Cat"); phone.see("Winter"); phone.see("Letters, size 17")
    }

    @Test fun habitsOfTheirOwn() {
        if (android.os.Build.VERSION.SDK_INT >= 33) phone.shell("pm grant $APP android.permission.POST_NOTIFICATIONS")
        phone.shop("yes"); phone.press("Settings"); phone.press("Reminders"); phone.press("Add another reminder"); phone.see("One reminder is free. More of them come with Plus."); phone.press("Start free trial"); phone.press("Back to my diary")
        phone.press("Add another reminder"); phone.see("Every morning"); phone.back(); phone.see("Every morning at 8:00 AM")
        phone.press("For an empty page"); phone.press("Add your own question"); phone.write("Did I drink water?"); phone.press("Keep"); phone.see("Did I drink water?"); phone.back(); phone.press("Journal"); phone.openEditor(); phone.see("Did I drink water?")
        phone.press("Begin with a template"); phone.press("My goal"); assertThat(phone.written).startsWith("# My goal"); phone.press("Save"); phone.see("What happened today?"); assertThat(notes).contains("- [ ] ")
    }

    @Test fun whenPlusEndsNothingIsTakenAway() {
        phone.hasAPhoto(); phone.shop("yes"); phone.press("Settings"); phone.press("Diary Plus"); phone.press("Start free trial"); phone.press("Back to my diary")
        phone.press("Where your house is"); phone.pressPicture("By the sea"); phone.press("Live here"); phone.see("By the sea"); phone.press("Font"); phone.pressPicture("Lora"); phone.press("Apply"); phone.see("Lora, size 17")
        phone.press("Journal"); phone.openEditor(); phone.type("sea"); addPhoto(); photos(1); addPhoto(); photos(2); phone.press("Save"); phone.see("What happened today?"); val before = notes
        phone.shop("over"); phone.stop(); phone.open(); assertThat(notes).isEqualTo(before); phone.press("Settings"); phone.see("By the sea"); phone.see("Lora, size 17")
        phone.press("Where your house is"); phone.press("Live here"); phone.press("Where your house is"); phone.pressPicture("Winter, with Plus"); phone.press("Live here with Plus"); phone.see("Quiet hills are free. The other seven places come with Plus."); phone.pressPicture("Close"); phone.back()
        phone.press("Journal"); phone.openEditor(1); phone.pressPicture("Photo"); phone.see("One photo in each entry is free. More in the same entry come with Plus."); phone.pressPicture("Close"); assertThat(notes).isEqualTo(before)
    }
}
