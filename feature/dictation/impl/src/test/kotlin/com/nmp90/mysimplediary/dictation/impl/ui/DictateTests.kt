package com.nmp90.mysimplediary.dictation.impl.ui

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.dictation.api.ui.DictateKey
import com.nmp90.mysimplediary.dictation.impl.FakeEar
import com.nmp90.mysimplediary.dictation.impl.data.StoredDictation
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.Track
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.speech.Heard
import com.nmp90.mysimplediary.speech.Hearing
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

private val monday = LocalDate(2026, 12, 14)

class DictateScreenPictureTest : PictureTest() {
    private val state = DictateState(monday, Step.Listening, "Took the long way home through the park. It was quiet, and I didn't look at my phone once.", "Then soup with Ana and", .6f, "en-US", listOf("bg-BG", "en-US"))
    private fun shot(name: String, s: DictateState, few: Boolean = true) = picture(name, if (few) Views.take(1) else Views) { DictateScreen(s, DictateActions()) }
    @Test fun intro() = shot("dictate-intro", state.copy(step = Step.Intro), few = false)
    @Test fun `on the phone`() = shot("dictate-intro-phone", state.copy(step = Step.Intro, online = false))
    @Test fun listening() = shot("dictate", state, few = false)
    @Test fun offline() = shot("dictate-offline", state.copy(step = Step.Offline, maybe = "", language = "bg-BG", text = "Слязох пеша до реката и седнах на пейката."))
    @Test fun quiet() = shot("dictate-quiet", state.copy(step = Step.Paused, maybe = "", quiet = true))
    @Test fun microphone() = shot("dictate-no-microphone", state.copy(step = Step.NoMicrophone, text = "", maybe = ""))
}
class LanguagesSheetPictureTest : PictureTest() { @Test fun languages() = picture("dictate-languages", Views.take(1)) { LanguagesSheet(DictateState(monday, languages = listOf("bg-BG", "en-US", "de-DE"))) {} } }

class DictateViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val ear = FakeEar(); private val notes = FakeNotes(listOf(Note(7, LocalDate(2026, 12, 1), null, "Сутрин.", listOf("#a"), Track("sleep", 2), changed = Instant.fromEpochMilliseconds(0)))); private val choice = StoredDictation(InMemoryPreferences())
    private fun open(key: DictateKey = DictateKey(), name: String = "n", own: String = "bg") = DictateViewModel(key, name, own, ear, choice, notes, FakeClock(), CoroutineScope(main.dispatcher)); private val DictateViewModel.now get() = state.value
    private fun ended(why: Heard.Why = Heard.Why.Silence) = Heard.Ended(why); private fun last() = notes.all.value.last()

    @Test fun `the first time it explains, later it does not`() { val m = open(); assertThat(m.now.step).isEqualTo(Step.Intro); assertThat(m.now.language).isEqualTo("bg-BG"); assertThat(ear.asked).isEmpty(); m.agree(); assertThat(open().now.step).isEqualTo(Step.Paused) }
    @Test fun `each sentence is written down at once and listening goes on`() { val m = open(); m.listen(); ear.say(Heard.Loud(.5f), Heard.Maybe("слязох пеша")); m.now.run { assertThat(maybe).isEqualTo("Слязох пеша"); assertThat(loud).isEqualTo(.5f) }; assertThat(notes.all.value).hasSize(1); ear.say(Heard.Surely("слязох пеша до реката"), ended()); assertThat(last().text).isEqualTo("Слязох пеша до реката."); assertThat(ear.asked).hasSize(2); ear.say(Heard.Surely("беше тихо")); assertThat(notes.all.value).hasSize(2); assertThat(last().text).isEqualTo("Слязох пеша до реката. Беше тихо.") }
    @Test fun `without internet what was said stays and it can be tried again`() { val m = open(); m.listen(); ear.say(Heard.Surely("едно"), Heard.Maybe("и две"), ended(Heard.Why.NoConnection)); m.now.run { assertThat(step).isEqualTo(Step.Offline); assertThat(text).isEqualTo("Едно. И две."); assertThat(maybe).isEmpty() }; assertThat(last().text).isEqualTo("Едно. И две."); m.listen(); assertThat(m.now.step).isEqualTo(Step.Listening) }
    @Test fun `when nobody talks the microphone is turned off`() { val m = open(); m.listen(); repeat(DictateViewModel.PATIENCE) { ear.say(ended()) }; m.now.run { assertThat(step).isEqualTo(Step.Paused); assertThat(quiet).isTrue() }; assertThat(ear.open).isFalse(); assertThat(ear.asked).hasSize(DictateViewModel.PATIENCE) }
    @Test fun `pausing keeps the words that were being heard`() { val m = open(); m.listen(); ear.say(Heard.Maybe("супа с ана")); m.pause(); assertThat(ear.open).isFalse(); assertThat(m.now.text).isEqualTo("Супа с ана."); assertThat(last().text).isEqualTo("Супа с ана."); assertThat(m.now.step).isEqualTo(Step.Paused) }
    @Test fun `it goes to the end of an entry and changes nothing else in it`() { val m = open(DictateKey(7)); assertThat(m.now.text).isEmpty(); m.listen(); ear.say(Heard.Surely("после супа")); notes.all.value.single().run { assertThat(text).isEqualTo("Сутрин.\n\nПосле супа."); assertThat(day).isEqualTo(LocalDate(2026, 12, 1)); assertThat(tags).containsExactly("#a"); assertThat(track).isEqualTo(Track("sleep", 2)) } }
    @Test fun `it ends with the entry, or with nothing when nothing was said`() { var got: Long? = -1; open().finish { got = it }; assertThat(got).isNull(); assertThat(notes.all.value).hasSize(1); val m = open(name = "m"); m.listen(); ear.say(Heard.Surely("а")); m.finish { got = it }; assertThat(got).isEqualTo(last().id); assertThat(ear.open).isFalse() }
    @Test fun `after the system has closed the app the same entry goes on`() { open().run { listen(); ear.say(Heard.Surely("едно")); pause() }; val again = open(); assertThat(again.now.text).isEqualTo("Едно."); again.listen(); ear.say(Heard.Surely("две")); assertThat(notes.all.value).hasSize(2); assertThat(last().text).isEqualTo("Едно. Две.") }
    @Test fun `another language is remembered and used at once`() { ear.place = Hearing.OnPhone; val m = open(); assertThat(m.now.online).isFalse(); m.listen(); m.speak("en-US"); assertThat(ear.asked).containsExactly("bg-BG", "en-US").inOrder(); assertThat(m.now.step).isEqualTo(Step.Listening); assertThat(open(own = "bg").now.language).isEqualTo("en-US"); assertThat(open(own = "bg").now.languages).containsExactly("bg-BG", "en-US") }
    @Test fun `a refused or a broken microphone is said`() { val m = open(); m.refused(); assertThat(m.now.step).isEqualTo(Step.NoMicrophone); m.listen(); ear.say(ended(Heard.Why.Broken)); assertThat(m.now.step).isEqualTo(Step.Broken); m.listen(); ear.say(ended(Heard.Why.NotAllowed)); assertThat(m.now.step).isEqualTo(Step.NoMicrophone); assertThat(DictateViewModel.usual("de-AT")).isEqualTo("de-AT"); assertThat(languageName("bg-BG")).isEqualTo("Български") }
    @Test fun `the choice is kept`() = runBlocking<Unit> { choice.agree(); choice.speak("en-US"); assertThat(choice.agreed.first()).isTrue(); assertThat(choice.language.first()).isEqualTo("en-US") }
}
