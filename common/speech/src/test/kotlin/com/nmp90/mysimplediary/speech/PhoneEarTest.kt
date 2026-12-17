package com.nmp90.mysimplediary.speech

import android.content.ComponentName
import android.content.Context
import android.content.IntentFilter
import android.os.Bundle
import android.os.Looper
import android.speech.RecognitionSupport
import android.speech.SpeechRecognizer
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.speech.Heard.Why
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSpeechRecognizer
import java.time.Duration

@RunWith(RobolectricTestRunner::class) @Config(sdk = [35])
class PhoneEarTest {
    private val context: Context = ApplicationProvider.getApplicationContext(); private val ear = PhoneEar(context)
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
    /** The phone says that it has a service for speech. */
    private fun withService() { val name = ComponentName("com.example", "Speech"); shadowOf(context.packageManager).run { addServiceIfNotPresent(name); addIntentFilterForService(name, IntentFilter("android.speech.RecognitionService")) } }

    @Before fun onlyOverTheInternet() = ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(false)
    private fun hears(language: String, meanwhile: () -> Unit = {}): Hearing? { var said: Hearing? = null; CoroutineScope(Dispatchers.Main).launch { said = ear.hears(language) }; idle(); meanwhile(); idle(); return said }

    @Test fun `where there is no service nothing is heard`() { assertThat(hears("bg-BG")).isEqualTo(Hearing.Nowhere); val heard = ArrayList<Heard>(); CoroutineScope(Dispatchers.Main).launch { ear.listen("bg-BG").collect { heard += it } }; idle(); assertThat(heard).containsExactly(Heard.Ended(Why.Broken)) }
    @Test fun `a language the phone has stays on the phone and another one does not`() {
        withService(); ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(true)
        fun has(vararg languages: String): () -> Unit = { shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerSupportResult(RecognitionSupport.Builder().setInstalledOnDeviceLanguages(languages.toList()).build()) }
        assertThat(hears("en-US", has("en-US", "de-DE"))).isEqualTo(Hearing.OnPhone); assertThat(hears("bg-BG", has("en-US"))).isEqualTo(Hearing.Online)
        assertThat(hears("en-US") { shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerSupportError(SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT) }).isEqualTo(Hearing.Online)
        assertThat(hears("en-US") { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3)) }).isEqualTo(Hearing.Online) // a phone that never answers
    }
    @Test fun `what the service says is passed on until it ends`() {
        withService(); val heard = ArrayList<Heard>(); val job = CoroutineScope(Dispatchers.Main).launch { assertThat(ear.hears("bg-BG")).isEqualTo(Hearing.Online); ear.listen("bg-BG").collect { heard += it } }; idle()
        val s = shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()); fun say(t: String) = Bundle().apply { putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(t)) }
        s.triggerOnPartialResults(say("слязох")); s.triggerOnRmsChanged(4f); s.triggerOnPartialResults(say(" ")); s.triggerOnResults(say("слязох пеша")); idle(); assertThat(heard).containsExactly(Heard.Maybe("слязох"), Heard.Loud(.5f), Heard.Surely("слязох пеша"), Heard.Ended(Why.Silence)).inOrder(); assertThat(job.isCompleted).isTrue()
    }
    @Test fun `an error ends it with its reason`() { withService(); val heard = ArrayList<Heard>(); CoroutineScope(Dispatchers.Main).launch { ear.listen("bg-BG").collect { heard += it } }; idle(); shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerOnError(SpeechRecognizer.ERROR_NETWORK); idle(); assertThat(heard).containsExactly(Heard.Ended(Why.NoConnection)) }
    @Test fun `a service that never answers is not talked to for long`() { withService(); val heard = ArrayList<Heard>(); fun listen() = CoroutineScope(Dispatchers.Main).launch { ear.listen("bg-BG").collect { heard += it } }
        listen(); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(9)); assertThat(heard).containsExactly(Heard.Ended(Why.Broken)); heard.clear()
        listen(); idle(); shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerOnReadyForSpeech(Bundle()); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(30)); assertThat(heard).isEmpty() }
    @Test fun `errors and languages`() { assertThat(listOf(7, 6, 1, 2, 4, 9, 3, 8).map(PhoneEar::why)).containsExactly(Why.Silence, Why.Silence, Why.NoConnection, Why.NoConnection, Why.NoConnection, Why.NotAllowed, Why.Broken, Why.Broken).inOrder(); assertThat(PhoneEar.same("bg", "bg-BG")).isTrue(); assertThat(PhoneEar.same("en-GB", "en-US")).isFalse(); assertThat(PhoneEar.same("ru-RU", "bg-BG")).isFalse() }
}
