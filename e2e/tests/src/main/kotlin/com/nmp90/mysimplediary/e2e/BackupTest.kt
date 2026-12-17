package com.nmp90.mysimplediary.e2e

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The locked copy in Google Drive, and the same diary on another phone. */
class BackupTest {
    @get:Rule val phone = Phone()
    private val notes get() = phone.tell("notes"); private val password = "long password 1"
    @Before fun begin() { phone.shell("rm -rf /sdcard/Android/data/$APP/files/drive"); phone.fresh(); start() }
    private fun start() { phone.open(); phone.press("Continue"); phone.see("What happened today?") }
    private fun write(text: String) { phone.press("What happened today?"); phone.write(text); phone.press("Save"); phone.see("What happened today?") }

    /** Turns the backup on and gives the eight words. */
    private fun turnOn(): List<String> {
        phone.shop("yes"); phone.press("Settings"); phone.press("Diary Plus"); phone.press("Start free trial"); phone.press("Back to my diary"); phone.press("Google Drive backup"); phone.fill(password, password); phone.press("Continue"); phone.see("Keep these eight words safe")
        val said = phone.words(); val words = (1..8).map { n -> said[said.indexOf("$n") + 1] }; phone.press("I have saved them"); phone.press("Turn on the backup"); phone.see("Your diary is safe"); return words
    }
    private fun bring(secret: String, byWords: Boolean = false) { if (byWords) phone.press("Use the eight words instead"); phone.fill(secret); phone.press("Bring it back") }

    @Test fun theDiaryIsTheSameOnAnotherPhone() {
        phone.hasAPhoto(); write("# Супа\nс @Ана #храна"); phone.openEditor(); phone.type("walk"); phone.pressPicture("Photo"); phone.press("Choose one"); phone.chooseAPhoto(); val end = System.currentTimeMillis() + 10_000; while ("](photo:" !in notes) { check(System.currentTimeMillis() < end) { "no photo in: $notes" }; Thread.sleep(150) }; phone.press("Save"); phone.see("What happened today?")
        turnOn(); assertThat(phone.words().any { "2 entries and 1 photo" in it }).isTrue(); val before = notes; for (f in phone.shell("ls /sdcard/Android/data/$APP/files/drive").lines().filter { it.startsWith("copy-") }) assertThat(phone.shell("cat /sdcard/Android/data/$APP/files/drive/$f")).doesNotContain("Супа")
        phone.another(); start(); assertThat(notes).isEmpty(); phone.press("I already have a diary in Google Drive"); phone.press("Look in Google Drive"); phone.see("We found your diary in Google Drive")
        bring("not the password"); phone.see("This password does not open it. Check for capital letters and the language of the keyboard."); assertThat(notes).isEmpty(); bring(password); phone.see("Your diary is here"); phone.press("Open my diary"); assertThat(notes).isEqualTo(before); phone.see("Супа")
        phone.stop(); phone.open(); assertThat(notes).isEqualTo(before); phone.press("Супа"); phone.see("@Ана")
    }

    @Test fun theEightWordsOpenItAndNothingIsDoubled() {
        write("едно"); val words = turnOn(); phone.another(); start(); write("две"); phone.press("Settings"); phone.press("Export, recently deleted"); phone.press("Bring your diary back"); phone.press("Look in Google Drive"); bring(words.reversed().joinToString(" "), byWords = true); phone.see("These words do not open it. Check their order and spelling.")
        bring(words.joinToString(" ") { it.uppercase() }); phone.see("1 entry was added or made newer."); phone.press("Open my diary"); assertThat(notes.split("|").map { it.substringAfterLast(' ') }).containsExactly("едно", "две")
        // The same once more changes nothing.
        phone.openAt("backup.api.ui.RestoreKey", ""); phone.press("Look in Google Drive"); bring(password); phone.see("Everything in the copy was already on this phone."); assertThat(notes.split("|")).hasSize(2)
    }

    @Test fun troubleNeverTouchesTheDiary() {
        write("важно"); turnOn(); val before = notes
        for ((how, said) in listOf("offline" to "There is no connection to Google Drive. Check your internet and try again.", "full" to "There is not enough room. Make some in Google Drive or on the phone and try again.")) { phone.back(); phone.press("Journal"); write("още $how"); phone.press("Settings"); phone.drive(how); phone.press("Google Drive backup"); phone.press("Back up now"); phone.see(said); phone.see("The newest copy was not sent"); phone.drive("online"); phone.press("Back up now"); phone.see("Your diary is safe") }
        phone.drive("closed"); phone.back(); phone.press("Journal"); write("без връзка"); phone.press("Settings"); phone.press("Google Drive backup"); phone.press("Back up now"); phone.see("The connection is broken"); phone.press("Connect again"); phone.see("Your diary is safe"); assertThat(notes).contains(before); val all = notes
        // The internet goes away in the middle of bringing it back. The other phone stays as it was, and the next try succeeds.
        phone.another(); start(); phone.press("I already have a diary in Google Drive"); phone.press("Look in Google Drive"); phone.see("We found your diary in Google Drive"); phone.shell("am broadcast --include-stopped-packages -n $APP/com.nmp90.mysimplediary.app.TestRemote --es drive cut --ei left 2"); bring(password); phone.see("There is no connection to Google Drive. Check your internet and try again."); assertThat(notes).isEmpty()
        phone.drive("online"); phone.press("Bring it back"); phone.see("Your diary is here"); assertThat(notes).isEqualTo(all)
    }
}
