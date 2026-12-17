package com.nmp90.mysimplediary.ai.impl.domain

import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.ondeviceai.Weights
import kotlinx.coroutines.flow.Flow

/** What AI does here. Each has a model of its own, because the small one cannot write and the large one does not fit every phone. */
enum class Helper(/** Exactly this version of the model. */ val model: Weights, /** In gigabytes, of the whole phone. */ val memory: Int, val plus: Boolean, /** Null when any will do. Decided by trying: see REDESIGN.md, part 14. */ val languages: Set<String>?) {
    Meaning(Weights("reader.litertlm", "$FROM/embeddinggemma-2-text-270m-litert-lm/resolve/9be6e8b90982095dc05c2bd162e4b954ee4dbac7/embeddinggemma-2-text-270m.litertlm", 164_626_432, "2d079ee2f6f066b1f368e8d7c819f55214eaef1d0513b312321901f30ab286fb"), 3, false, null),
    Answers(Weights("writer.litertlm", "$FROM/gemma-4-E2B-it-litert-lm/resolve/ee5aff3ceb300961612fa38b314dd4ff8dfabea0/gemma-4-E2B-it.litertlm", 2_481_831_936, "3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415"), 8, true, setOf("en")),
}
private const val FROM = "https://huggingface.co/litert-community"

sealed interface HelperState {
    /** [here] is the part, from 0 to 1, that has come before. */
    data class Off(val here: Float = 0f, val failed: Outcome.Reason? = null) : HelperState
    /** It comes by itself as soon as there is Wi-Fi. */
    data class Waiting(val here: Float) : HelperState
    data class Coming(val here: Float) : HelperState
    data object Checking : HelperState
    data object On : HelperState
    /** Nothing is brought that this phone could not run or would write badly. [here] is a model from before that only takes room now. */
    data class Unfit(val why: Why, val here: Boolean = false) : HelperState
    enum class Why { Phone, Language }
}

interface Helpers {
    fun state(helper: Helper): Flow<HelperState>
    suspend fun bring(helper: Helper)
    /** Stops bringing it. What has come stays for another time. */
    suspend fun stop(helper: Helper)
    suspend fun remove(helper: Helper)
}

/** Where each model is taken from. Only the end-to-end tests take them from elsewhere. */
fun interface Catalogue { fun of(helper: Helper): Weights }

/** How many entries the model has not read yet. */
interface StillToRead { val left: Flow<Int> }

/** What matters about the phone. [hot] is when it asks for less work. */
interface PhoneFacts { val hot: Boolean; /** In bytes. */ val memory: Long; /** A processor the library knows. */ val known: Boolean; /** As in "en". */ val language: String }

fun PhoneFacts.unfit(h: Helper): HelperState.Why? = when {
    // Makers count eight gigabytes before the phone takes its own share.
    !known || memory < h.memory * 1_000_000_000L * 85 / 100 -> HelperState.Why.Phone
    h.languages != null && language !in h.languages -> HelperState.Why.Language
    else -> null
}
