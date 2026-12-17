package com.nmp90.mysimplediary.app

import com.nmp90.mysimplediary.speech.Ear
import com.nmp90.mysimplediary.speech.Heard
import com.nmp90.mysimplediary.speech.Hearing
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Hears what the tests say with `--es say words_with_underscores`. `silence`, `offline` and `broken` end the listening, as a real ear does. */
class TestEar : Ear {
    override suspend fun hears(language: String) = if (language.startsWith("en")) Hearing.OnPhone else Hearing.Online
    override fun listen(language: String): Flow<Heard> = flow { while (true) { when (val w = said.receive()) {
        "silence" -> { emit(Heard.Ended(Heard.Why.Silence)); return@flow }; "offline" -> { emit(Heard.Ended(Heard.Why.NoConnection)); return@flow }; "broken" -> { emit(Heard.Ended(Heard.Why.Broken)); return@flow }
        else -> w.replace('_', ' ').let { emit(Heard.Loud(.7f)); emit(Heard.Maybe(it.substringBeforeLast(' '))); emit(Heard.Surely(it)); emit(Heard.Ended(Heard.Why.Silence)); return@flow }
    } } }
    companion object { private val said = Channel<String>(Channel.UNLIMITED); fun say(words: String) { said.trySend(words) } }
}
