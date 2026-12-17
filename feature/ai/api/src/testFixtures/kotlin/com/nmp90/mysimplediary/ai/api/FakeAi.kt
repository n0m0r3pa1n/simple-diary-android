package com.nmp90.mysimplediary.ai.api

import com.nmp90.mysimplediary.ai.api.domain.Meaning
import com.nmp90.mysimplediary.ai.api.domain.Near
import com.nmp90.mysimplediary.ai.api.domain.Teller
import com.nmp90.mysimplediary.ai.api.domain.Told
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

/** [close] are the entries that mean what is asked, whatever is asked. */
public class FakeMeaning(public var close: List<Near> = emptyList(), on: Boolean = true) : Meaning {
    override val ready: MutableStateFlow<Boolean> = MutableStateFlow(on); override val caughtUp: MutableStateFlow<Int> = MutableStateFlow(0); public val asked: MutableList<String> = ArrayList()
    override suspend fun near(question: String, among: Set<Long>?, most: Int): List<Near> { asked += question; return if (!ready.value) emptyList() else close.filter { among == null || it.note in among }.take(most) }
}

/** Says [pieces] one after another. [given] is everything it was shown. */
public class FakeTeller(public var pieces: List<String> = listOf("It started heavy ", "and got lighter."), on: Boolean = true) : Teller {
    override val ready: MutableStateFlow<Boolean> = MutableStateFlow(on); public val given: MutableList<String> = ArrayList(); public var pause: suspend () -> Unit = {}; public var ends: Boolean = true
    override fun tell(facts: String): Flow<Told> = flow { given += facts; var all = ""; for (p in pieces) { pause(); all += p; emit(Told(all, false)) }; if (ends) emit(Told(all, true)) }
}
