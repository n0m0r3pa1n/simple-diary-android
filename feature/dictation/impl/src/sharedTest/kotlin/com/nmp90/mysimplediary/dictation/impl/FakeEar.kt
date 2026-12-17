package com.nmp90.mysimplediary.dictation.impl

import com.nmp90.mysimplediary.speech.Ear
import com.nmp90.mysimplediary.speech.Heard
import com.nmp90.mysimplediary.speech.Hearing
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Hears what the test tells it. [asked] are the languages it was asked to listen in, once for each time it began. */
class FakeEar(var place: Hearing = Hearing.Online) : Ear {
    private val says = Channel<Heard>(Channel.UNLIMITED); val asked = ArrayList<String>(); var open = false; private set
    fun say(vararg h: Heard) { for (x in h) says.trySend(x) }
    override suspend fun hears(language: String) = place
    override fun listen(language: String): Flow<Heard> = flow { asked += language; open = true; try { while (true) { val h = says.receive(); emit(h); if (h is Heard.Ended) break } } finally { open = false } }
}
