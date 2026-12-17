package com.nmp90.mysimplediary.e2e

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Telling instead of writing. The voice is played by the tests; a real one is tried by people. */
class TellTest {
    @get:Rule val phone = Phone()
    private val notes get() = phone.tell("notes")
    @Before fun begin() { phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?") }

    @Test fun theFirstTime() {
        phone.pressPicture("Tell it instead of writing"); phone.see("Only the text is kept"); phone.see("The diary never saves the sound."); phone.press("Allow the microphone"); phone.allow(true); phone.see("Listening")
        phone.say("took the long way home"); phone.see("Took the long way home."); assertThat(notes).endsWith("Took the long way home."); phone.say("then soup with ana"); phone.see("Took the long way home. Then soup with ana."); phone.press("Done")
        phone.see("Save"); phone.write("Took the long way home. Then soup with @Ana."); phone.press("Save"); phone.see("What happened today?"); assertThat(notes).endsWith("soup with @Ana."); assertThat(notes.split("|")).hasSize(1)
        assertThat(phone.tell("files").split("|").filter { Regex("(?i).*\\.(wav|mp3|ogg|opus|3gp|m4a|aac|amr|pcm|flac|raw)").matches(it) }).isEmpty()
        // The second time it begins at once, and from an entry it goes on under what is there.
        phone.press("Took the long way home. Then soup with @Ana."); phone.pressPicture("Tell it"); phone.see("Listening"); phone.say("and tea"); phone.see("And tea."); phone.press("Done"); phone.see("Save"); assertThat(phone.written).isEqualTo("Took the long way home. Then soup with @Ana.\n\nAnd tea."); phone.press("Save"); phone.see("What happened today?"); assertThat(notes.split("|")).hasSize(1)
    }

    @Test fun whateverInterruptsWhatWasSaidStays() {
        phone.pressPicture("Tell it instead of writing"); phone.press("Allow the microphone"); phone.allow(true); phone.say("one thing"); phone.see("One thing."); phone.say("offline"); phone.see("No internet right now"); phone.see("One thing."); phone.press("Try again"); phone.see("Listening"); phone.say("another"); phone.see("One thing. Another.")
        repeat(4) { phone.say("silence") }; phone.see("Nothing was heard for a while, so the microphone was turned off."); phone.press("Go on"); phone.see("Listening")
        // The phone rings, or the person goes elsewhere: nothing is heard any more, and nothing is lost.
        phone.device.pressHome(); Thread.sleep(800); phone.open(); phone.see("Not listening"); phone.see("One thing. Another."); phone.killInBackground(); assertThat(notes).endsWith("One thing. Another.")
    }

    @Test fun withoutAMicrophoneOneTypes() { phone.pressPicture("Tell it instead of writing"); phone.press("Allow the microphone"); phone.allow(false); phone.see("The microphone is not allowed"); phone.press("Keep typing"); phone.see("What happened today?"); assertThat(notes).isEmpty() }
}
