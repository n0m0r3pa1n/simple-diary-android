package com.nmp90.mysimplediary.speech

import android.content.ComponentName
import android.content.Context
import android.content.IntentFilter
import android.os.Bundle
import android.os.Looper
import android.speech.SpeechRecognizer
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.speech.Heard.Why
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.toList
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSpeechRecognizer

@RunWith(RobolectricTestRunner::class) @Config(sdk = [30])
class PhoneEarTest {
    private val context: Context = ApplicationProvider.getApplicationContext(); private val ear = PhoneEar(context)
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
    /** The phone says that it has a service for speech. */
    private fun withService() { val name = ComponentName("com.example", "Speech"); shadowOf(context.packageManager).run { addServiceIfNotPresent(name); addIntentFilterForService(name, IntentFilter("android.speech.RecognitionService")) } }

    @Test fun `where there is no service nothing is heard`() = runBlocking<Unit> { assertThat(ear.hears("bg-BG")).isEqualTo(Hearing.Nowhere); assertThat(ear.listen("bg-BG").toList()).containsExactly(Heard.Ended(Why.Broken)) }
    @Test fun `what the service says is passed on until it ends`() {
        withService(); val heard = ArrayList<Heard>(); val job = CoroutineScope(Dispatchers.Main).launch { assertThat(ear.hears("bg-BG")).isEqualTo(Hearing.Online); ear.listen("bg-BG").collect { heard += it } }; idle()
        val s = shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()); fun say(t: String) = Bundle().apply { putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(t)) }
        s.triggerOnPartialResults(say("слязох")); s.triggerOnRmsChanged(4f); s.triggerOnPartialResults(say(" ")); s.triggerOnResults(say("слязох пеша")); idle(); assertThat(heard).containsExactly(Heard.Maybe("слязох"), Heard.Loud(.5f), Heard.Surely("слязох пеша"), Heard.Ended(Why.Silence)).inOrder(); assertThat(job.isCompleted).isTrue()
    }
    @Test fun `an error ends it with its reason`() { withService(); val heard = ArrayList<Heard>(); CoroutineScope(Dispatchers.Main).launch { ear.listen("bg-BG").collect { heard += it } }; idle(); shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerOnError(SpeechRecognizer.ERROR_NETWORK); idle(); assertThat(heard).containsExactly(Heard.Ended(Why.NoConnection)) }
    @Test fun `errors and languages`() { assertThat(listOf(7, 6, 1, 2, 4, 9, 3, 8).map(PhoneEar::why)).containsExactly(Why.Silence, Why.Silence, Why.NoConnection, Why.NoConnection, Why.NoConnection, Why.NotAllowed, Why.Broken, Why.Broken).inOrder(); assertThat(PhoneEar.same("bg", "bg-BG")).isTrue(); assertThat(PhoneEar.same("en-GB", "en-US")).isFalse(); assertThat(PhoneEar.same("ru-RU", "bg-BG")).isFalse() }
}
