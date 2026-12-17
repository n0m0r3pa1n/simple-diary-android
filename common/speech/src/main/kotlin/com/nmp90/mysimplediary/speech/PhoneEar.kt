package com.nmp90.mysimplediary.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.annotation.TargetApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** What Android already has for this. All of it must be called from the main thread. */
class PhoneEar(private val context: Context) : Ear {
    private fun intent(language: String) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1).putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName).apply { if (Build.VERSION.SDK_INT >= 33) putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY) }

    override suspend fun hears(language: String): Hearing = withContext(Dispatchers.Main.immediate) {
        if (Build.VERSION.SDK_INT >= 33 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context) && withTimeoutOrNull(2_000) { installed(language) } == true) Hearing.OnPhone
        else if (SpeechRecognizer.isRecognitionAvailable(context)) Hearing.Online else Hearing.Nowhere
    }

    @TargetApi(33) private suspend fun installed(language: String): Boolean = suspendCancellableCoroutine { go ->
        val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context); go.invokeOnCancellation { context.mainExecutor.execute(recognizer::destroy) }
        recognizer.checkRecognitionSupport(intent(language), context.mainExecutor, object : RecognitionSupportCallback {
            override fun onSupportResult(support: RecognitionSupport) { recognizer.destroy(); if (go.isActive) go.resume(support.installedOnDeviceLanguages.any { same(it, language) }) }
            override fun onError(error: Int) { recognizer.destroy(); if (go.isActive) go.resume(false) }
        })
    }

    override fun listen(language: String): Flow<Heard> = callbackFlow {
        val where = hears(language); if (where == Hearing.Nowhere) { trySend(Heard.Ended(Heard.Why.Broken)); close(); return@callbackFlow }
        val recognizer = if (where == Hearing.OnPhone && Build.VERSION.SDK_INT >= 31) SpeechRecognizer.createOnDeviceSpeechRecognizer(context) else SpeechRecognizer.createSpeechRecognizer(context)
        // Some services never answer at all, and nobody should go on talking to them.
        val late = launch { delay(ANSWERS_IN); trySend(Heard.Ended(Heard.Why.Broken)); close() }
        fun first(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onPartialResults(results: Bundle?) { late.cancel(); first(results).let { if (it.isNotEmpty()) trySend(Heard.Maybe(it)) } }
            override fun onResults(results: Bundle?) { first(results).let { if (it.isNotEmpty()) trySend(Heard.Surely(it)) }; trySend(Heard.Ended(Heard.Why.Silence)); close() }
            override fun onError(error: Int) { trySend(Heard.Ended(why(error))); close() }
            // Services give decibels, usually from -2 for a quiet room to 10 for a voice nearby.
            override fun onRmsChanged(db: Float) { trySend(Heard.Loud(((db + 2) / 12).coerceIn(0f, 1f))) }
            override fun onReadyForSpeech(params: Bundle?) = late.cancel()
            override fun onBeginningOfSpeech() = late.cancel()
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(type: Int, params: Bundle?) = Unit
        })
        recognizer.startListening(intent(language)); awaitClose { recognizer.cancel(); recognizer.destroy() }
    }.buffer(64).flowOn(Dispatchers.Main.immediate)

    internal companion object {
        fun why(error: Int): Heard.Why = when (error) {
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> Heard.Why.Silence
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER, SERVER_GONE -> Heard.Why.NoConnection
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> Heard.Why.NotAllowed
            else -> Heard.Why.Broken
        }
        private const val SERVER_GONE = 11; private const val ANSWERS_IN = 8_000L
        /** "bg" and "bg-BG" are the same here. */
        fun same(a: String, b: String): Boolean { val x = Locale.forLanguageTag(a); val y = Locale.forLanguageTag(b); return x.language == y.language && (x.country.isEmpty() || y.country.isEmpty() || x.country == y.country) }
    }
}
