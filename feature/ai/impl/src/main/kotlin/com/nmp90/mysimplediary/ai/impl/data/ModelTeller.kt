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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.takeWhile

@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class, binding<Teller>()) @ContributesIntoSet(AppScope::class, binding<StartTask>())
class ModelTeller(helpers: Helpers, plus: Plus, shelf: Shelf, catalogue: Catalogue, engines: Engines, private val sight: InSight, private val phone: PhoneFacts, scope: CoroutineScope) : Teller, StartTask {
    private val writer = Awake(scope) { engines.writer(shelf.file(catalogue.of(Helper.Answers))) }
    override val ready: Flow<Boolean> = combine(helpers.state(Helper.Answers), plus.active) { s, paid -> s == HelperState.On && paid }.distinctUntilChanged()

    /** A model that nobody can see the work of gives its memory back. */
    override suspend fun run() = combine(ready, sight.screens.map { it > 0 }) { r, seen -> r && seen }.distinctUntilChanged().collect { if (!it) writer.sleep() }

    override fun tell(rules: String, facts: String): Flow<Told> = flow {
        if (phone.hot) return@flow
        writer.use { w -> var all = ""; var whole = true; w.write(rules, facts).takeWhile { (sight.screens.value > 0 && !phone.hot).also { whole = it } }.collect { all += it; emit(Told(all.trim(), false)) }; if (whole && all.isNotBlank()) emit(Told(all.trim(), true)) }
    }
}
