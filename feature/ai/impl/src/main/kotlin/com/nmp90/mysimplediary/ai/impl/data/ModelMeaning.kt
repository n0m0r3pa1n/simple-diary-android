package com.nmp90.mysimplediary.ai.impl.data

import com.nmp90.mysimplediary.ai.api.domain.Meaning
import com.nmp90.mysimplediary.ai.api.domain.Near
import com.nmp90.mysimplediary.ai.impl.domain.Catalogue
import com.nmp90.mysimplediary.ai.impl.domain.Closeness
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.HelperState
import com.nmp90.mysimplediary.ai.impl.domain.Helpers
import com.nmp90.mysimplediary.ai.impl.domain.PhoneFacts
import com.nmp90.mysimplediary.ai.impl.domain.Read
import com.nmp90.mysimplediary.ai.impl.domain.ReadEntries
import com.nmp90.mysimplediary.ai.impl.domain.StillToRead
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.WholeDiary
import com.nmp90.mysimplediary.ondeviceai.Engines
import com.nmp90.mysimplediary.ondeviceai.Shelf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

/** Reads the entries while the diary is open, the newest first, and then only those whose words have changed. */
@Inject @SingleIn(AppScope::class) @ContributesBinding(AppScope::class, binding<Meaning>()) @ContributesBinding(AppScope::class, binding<StillToRead>()) @ContributesIntoSet(AppScope::class, binding<StartTask>())
class ModelMeaning(private val helpers: Helpers, shelf: Shelf, catalogue: Catalogue, engines: Engines, private val diary: WholeDiary, private val read: ReadEntries, private val sight: InSight, private val phone: PhoneFacts, private val on: DiaryDispatchers, scope: CoroutineScope) : Meaning, StillToRead, StartTask {
    private val reader = Awake(scope) { engines.reader(shelf.file(catalogue.of(Helper.Meaning))) }
    override val ready: Flow<Boolean> = helpers.state(Helper.Meaning).map { it == HelperState.On }.distinctUntilChanged()
    override val left = MutableStateFlow(0); override val caughtUp = MutableStateFlow(0)

    override suspend fun run() = combine(helpers.state(Helper.Meaning), sight.seen) { s, seen -> s to seen }.distinctUntilChanged().collectLatest { (state, seen) -> when {
        state == HelperState.On && seen -> diary.all.collectLatest { keepUp(it) }
        // Its numbers are of no use without it.
        state is HelperState.Off -> { reader.sleep(); left.value = 0; if (read.stamps().isNotEmpty()) read.clear() }
        else -> reader.sleep()
    } }

    internal suspend fun keepUp(notes: List<Note>) = withContext(on.work) {
        val known = read.stamps(); val stamps = notes.associate { it.id to Closeness.stamp(it.text) }; (known.keys - stamps.keys).let { if (it.isNotEmpty()) read.remove(it) }
        val new = notes.filter { known[it.id] != stamps[it.id] }.sortedByDescending { it.day }; left.value = new.size; if (new.isEmpty()) { caughtUp.value++; return@withContext }
        // While somebody writes, the entry changes with each letter.
        delay(2.seconds)
        for (n in new) {
            while (phone.hot) delay(30.seconds)
            val texts = Closeness.texts(n); val vectors = if (texts.isEmpty()) emptyList() else reader.use { r -> texts.map { Closeness.small(r.read(it)) } } ?: return@withContext
            read.put(n.id, Read(stamps.getValue(n.id), vectors)); left.value--
        }
        caughtUp.value++
    }

    override suspend fun near(question: String, among: Set<Long>?, most: Int): List<Near> {
        if (question.isBlank() || !ready.first()) return emptyList(); val q = reader.use { it.read(Closeness.question(question)) } ?: return emptyList()
        return withContext(on.work) { Closeness.rank(q, read.all(), among, most) }
    }
}
