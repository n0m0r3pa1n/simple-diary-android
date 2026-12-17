package com.nmp90.mysimplediary.ai.impl.data

import com.nmp90.mysimplediary.ai.impl.domain.Catalogue
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.HelperState
import com.nmp90.mysimplediary.ai.impl.domain.Helpers
import com.nmp90.mysimplediary.ai.impl.domain.PhoneFacts
import com.nmp90.mysimplediary.ai.impl.domain.unfit
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.ondeviceai.OnShelf
import com.nmp90.mysimplediary.ondeviceai.Shelf
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/** What the person has chosen is remembered, so that bringing goes on after a restart. "ai." stays on this phone: another one may not be able to. */
@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class)
class StoredHelpers(private val shelf: Shelf, private val catalogue: Catalogue, private val preferences: Preferences, private val phone: PhoneFacts, private val courier: Courier) : Helpers {
    private fun wanted(h: Helper) = Preference.switch("ai.wanted.${h.name}", false)
    private fun failed(h: Helper) = Preference.text("ai.failed.${h.name}", "")

    override fun state(helper: Helper): Flow<HelperState> = combine(shelf.state(catalogue.of(helper)), preferences.watch(wanted(helper)), preferences.watch(failed(helper))) { on, wanted, failed ->
        val why = phone.unfit(helper); fun part(n: Long) = n.toFloat() / catalogue.of(helper).bytes
        when {
            on == OnShelf.Ready && why == null -> HelperState.On
            why != null -> HelperState.Unfit(why, here = on == OnShelf.Ready)
            on is OnShelf.Coming -> HelperState.Coming(part(on.here)); on == OnShelf.Checking -> HelperState.Checking
            else -> part((on as OnShelf.Missing).here).let { if (wanted) HelperState.Waiting(it) else HelperState.Off(it, Outcome.Reason.entries.firstOrNull { r -> r.name == failed }) }
        }
    }.distinctUntilChanged()

    override suspend fun bring(helper: Helper) { if (phone.unfit(helper) != null) return; withContext(NonCancellable) { preferences.set(failed(helper), ""); preferences.set(wanted(helper), true); courier.send(helper) } }
    override suspend fun stop(helper: Helper) = withContext(NonCancellable) { preferences.set(wanted(helper), false); courier.recall(helper) }
    override suspend fun remove(helper: Helper) = withContext(NonCancellable) { stop(helper); shelf.remove(catalogue.of(helper)) }

    /** One attempt, with the right network. False when it should be tried again later. */
    suspend fun fetch(helper: Helper): Boolean = when (val how = shelf.bring(catalogue.of(helper))) {
        is Outcome.Done -> { preferences.set(wanted(helper), false); true }
        is Outcome.Failed -> if (how.reason == Outcome.Reason.NoConnection) false else { preferences.set(failed(helper), how.reason.name); preferences.set(wanted(helper), false); true }
    }
}
