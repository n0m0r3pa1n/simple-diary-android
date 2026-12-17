package com.nmp90.mysimplediary.e2e

import com.google.common.truth.Truth.assertThat
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** The thin path of phase 0: first opening, a choice, another screen, and everything still there after a restart. */
class LookTest {
    @get:Rule val phone = Phone()

    @Test fun theFirstChoiceIsAskedOnceAndKept() {
        phone.fresh(); phone.open()
        phone.see("Choose your look"); phone.press("Rose"); phone.press("Dark"); phone.press("Continue"); phone.press("Settings")
        phone.see("Rose, dark")
        phone.stop(); phone.open(); phone.press("Settings")
        phone.see("Rose, dark"); assertThat(phone.sees("Continue")).isFalse()
    }

    @Test fun theChoiceIsChangedFromSettings() {
        phone.fresh(); phone.open(); phone.press("Continue"); phone.press("Settings")
        phone.press("Theme"); phone.see("Choose your look"); phone.press("Rose"); phone.back(); phone.see("Rose, light or dark with the system")
    }

    @Test fun theScreenIsTheSameAfterTheSystemClosesTheApp() {
        phone.fresh(); phone.open(); phone.press("Continue"); phone.press("Settings"); phone.press("Theme"); phone.see("Choose your look")
        phone.killInBackground(); phone.open()
        phone.see("Choose your look"); phone.back(); phone.see("How it looks")
    }

    @Test fun theHouseAndTheLettersAreChosenAndKept() {
        phone.fresh(); phone.open(); phone.press("Where your house is"); phone.see("Where is your house?")
        phone.pressPicture("By the sea, with Plus"); phone.press("Live here with Plus"); phone.see("Quiet hills are free. The other seven places come with Plus."); phone.pressPicture("Close")
        phone.see("Where is your house?"); phone.back(); phone.press("Continue"); phone.press("Settings")
        phone.see("Quiet hills"); phone.press("Font"); phone.pressPicture("Literata"); phone.pressPicture("Larger text"); phone.press("Apply"); phone.see("Literata, size 18")
        phone.stop(); phone.open(); phone.press("Settings"); phone.see("Literata, size 18")
    }

    @Test fun theAppSpeaksBulgarian() {
        assumeTrue("per-app languages came with Android 13", android.os.Build.VERSION.SDK_INT >= 33)
        phone.fresh(); phone.language("bg-BG"); phone.open(); phone.press("Продължи"); phone.see("Какво се случи днес?"); phone.press("Настройки"); phone.see("Как изглежда"); phone.see("Салвия, светло или тъмно със системата")
    }

    @Test fun theTestsCanMoveTheClock() {
        phone.fresh(); val today = phone.moveClock(0); val later = phone.moveClock(3 * 24 * 60)
        assertThat(java.time.LocalDate.parse(later)).isEqualTo(java.time.LocalDate.parse(today).plusDays(3)); phone.stop(); assertThat(phone.moveClock(0)).isEqualTo(later)
    }
}
