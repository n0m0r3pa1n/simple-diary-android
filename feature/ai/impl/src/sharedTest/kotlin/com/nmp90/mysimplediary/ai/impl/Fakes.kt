package com.nmp90.mysimplediary.ai.impl

import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.HelperState
import com.nmp90.mysimplediary.ai.impl.domain.Helpers
import com.nmp90.mysimplediary.ai.impl.domain.PhoneFacts
import com.nmp90.mysimplediary.ai.impl.domain.StillToRead
import kotlinx.coroutines.flow.MutableStateFlow

/** Does at once what it is told, and remembers it. */
class FakeHelpers(meaning: HelperState = HelperState.Off(), answers: HelperState = HelperState.Off()) : Helpers {
    val states = mapOf(Helper.Meaning to MutableStateFlow(meaning), Helper.Answers to MutableStateFlow(answers)); val told = ArrayList<String>()
    override fun state(helper: Helper) = states.getValue(helper)
    override suspend fun bring(helper: Helper) { told += "bring $helper"; state(helper).value = HelperState.Waiting(0f) }
    override suspend fun stop(helper: Helper) { told += "stop $helper"; state(helper).value = HelperState.Off(.4f) }
    override suspend fun remove(helper: Helper) { told += "remove $helper"; state(helper).value = HelperState.Off() }
}
class FakePhone(override val memory: Long = 12_000_000_000, override val known: Boolean = true, override val language: String = "en", override var hot: Boolean = false) : PhoneFacts
class FakeStill : StillToRead { override val left = MutableStateFlow(0) }
