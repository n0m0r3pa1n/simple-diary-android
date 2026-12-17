package com.nmp90.mysimplediary.ai.impl.data

import com.nmp90.mysimplediary.ai.api.domain.Teller
import com.nmp90.mysimplediary.ai.api.domain.Told
import com.nmp90.mysimplediary.ai.impl.domain.Catalogue
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.HelperState
import com.nmp90.mysimplediary.ai.impl.domain.Helpers
import com.nmp90.mysimplediary.ai.impl.domain.PhoneFacts
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.ondeviceai.Engines
import com.nmp90.mysimplediary.ondeviceai.Shelf
import com.nmp90.mysimplediary.plus.api.domain.Plus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.takeWhile

/** What the writer keeps to. A change here is a change of the model: run `TrialOfModelsTest` after it. */
internal const val RULES = "You help a person remember what they wrote in their own private diary. Be warm and plain. Speak to them as \"you\".\nRules:\n" +
    "- Use only the entries and numbers you are given. Never add events, people, reasons or feelings that are not in them.\n- The entries were written by the person you are talking to: \"I\" in an entry is \"you\" in your answer.\n" +
    "- If the entries do not say it, answer that you cannot find it in their entries.\n- Read dates carefully. An appointment that was planned is not one that happened.\n- No advice, no diagnosis, no lists, no headings, no emoji. Four sentences at most."

@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class, binding<Teller>()) @ContributesIntoSet(AppScope::class, binding<StartTask>())
class ModelTeller(helpers: Helpers, plus: Plus, shelf: Shelf, catalogue: Catalogue, engines: Engines, private val sight: InSight, private val phone: PhoneFacts, scope: CoroutineScope) : Teller, StartTask {
    private val writer = Awake(scope) { engines.writer(shelf.file(catalogue.of(Helper.Answers))) }
    override val ready: Flow<Boolean> = combine(helpers.state(Helper.Answers), plus.active) { s, paid -> s == HelperState.On && paid }.distinctUntilChanged()

    /** A model that nobody can see the work of gives its memory back. */
    override suspend fun run() = combine(ready, sight.seen) { r, seen -> r && seen }.distinctUntilChanged().collect { if (!it) writer.sleep() }

    override fun tell(facts: String): Flow<Told> = flow {
        if (phone.hot) return@flow
        writer.use { w -> var all = ""; var whole = true; w.write(RULES, facts).takeWhile { (sight.seen.value && !phone.hot).also { whole = it } }.collect { all += it; emit(Told(all.trim(), false)) }; if (whole && all.isNotBlank()) emit(Told(all.trim(), true)) }
    }
}
