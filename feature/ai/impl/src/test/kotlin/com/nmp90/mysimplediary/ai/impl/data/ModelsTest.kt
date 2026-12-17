package com.nmp90.mysimplediary.ai.impl.data

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.api.domain.Told
import com.nmp90.mysimplediary.ai.impl.FakeHelpers
import com.nmp90.mysimplediary.ai.impl.FakePhone
import com.nmp90.mysimplediary.ai.impl.domain.Catalogue
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.HelperState
import com.nmp90.mysimplediary.ai.impl.domain.Read
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.GraphOwner
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeWholeDiary
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.ondeviceai.Engines
import com.nmp90.mysimplediary.ondeviceai.Reader
import com.nmp90.mysimplediary.ondeviceai.Shelf
import com.nmp90.mysimplediary.ondeviceai.Weights
import com.nmp90.mysimplediary.ondeviceai.Writer
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.InetSocketAddress
import java.security.MessageDigest

class AppWithHelpers : Application(), GraphOwner { lateinit var helpers: StoredHelpers; override val graph: Any = object : FetchPart { override val storedHelpers get() = helpers } }

/** Says yes to the words it was given, and counts how often it was started and closed. */
class TestModels(private val close: Map<String, Float> = emptyMap()) : Engines {
    val read = ArrayList<String>(); val given = ArrayList<String>(); var started = 0; var closed = 0; var works = true; var between: suspend (Int) -> Unit = {}
    override suspend fun reader(model: File): Reader? = if (!works) null else object : Reader { init { started++ }; override suspend fun read(text: String) = FloatArray(16).also { v -> read += text; val c = if ("query" in text) 1f else close.entries.firstOrNull { it.key in text }?.value ?: 0f; v[0] = c; v[1] = kotlin.math.sqrt(1 - c * c) }; override fun close() { closed++ } }
    override suspend fun writer(model: File): Writer? = if (!works) null else object : Writer { init { started++ }; override fun write(rules: String, text: String): Flow<String> = flow { given += text; for (i in 0..2) { between(i); emit(listOf("Едно", " две", " три.")[i]) } }; override fun close() { closed++ } }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35], application = AppWithHelpers::class)
class ModelsTest {
    @get:Rule val temp = TemporaryFolder()
    private val context: AppWithHelpers = ApplicationProvider.getApplicationContext(); private val preferences = InMemoryPreferences(); private val phone = FakePhone(); private val bytes = ByteArray(20_000) { it.toByte() }; private var says = 200
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { createContext("/") { x -> if (says == 200) { x.sendResponseHeaders(200, bytes.size.toLong()); x.responseBody.use { it.write(bytes) } } else { x.sendResponseHeaders(says, -1); x.close() } } }
    private val sum = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }; private val catalogue = Catalogue { Weights(it.model.name, "http://127.0.0.1:${server.address.port}/m", bytes.size.toLong(), sum) }
    private val shelf by lazy { Shelf(File(temp.root, "m"), Dispatchers.IO) { Long.MAX_VALUE } }; private val courier by lazy { WorkCourier(context) }; private val helpers by lazy { StoredHelpers(shelf, catalogue, preferences, phone, courier) }
    @Before fun begin() { server.start(); WorkManagerTestInitHelper.initializeTestWorkManager(context, Configuration.Builder().build()); context.helpers = helpers }
    @After fun end() = server.stop(0)
    private suspend fun now(h: Helper = Helper.Meaning) = helpers.state(h).first(); private fun work(h: Helper = Helper.Meaning) = WorkManager.getInstance(context).getWorkInfosForUniqueWork("ai.${h.name}").get().lastOrNull()
    private suspend fun run(h: Helper = Helper.Meaning) = TestListenableWorkerBuilder<FetchWorker>(context as Context, workDataOf("helper" to h.name)).build().doWork()

    @Test fun `it waits for wifi, comes and is there`() = runBlocking<Unit> {
        assertThat(now()).isEqualTo(HelperState.Off()); helpers.bring(Helper.Meaning); assertThat(now()).isEqualTo(HelperState.Waiting(0f)); work()!!.run { assertThat(constraints.requiredNetworkType).isEqualTo(NetworkType.UNMETERED); assertThat(state).isEqualTo(WorkInfo.State.ENQUEUED) }
        assertThat(run()).isEqualTo(ListenableWorker.Result.success()); assertThat(now()).isEqualTo(HelperState.On); helpers.remove(Helper.Meaning); assertThat(now()).isEqualTo(HelperState.Off()); assertThat(shelf.file(catalogue.of(Helper.Meaning)).exists()).isFalse()
    }
    @Test fun `without a connection it goes on waiting, and what is broken says so`() = runBlocking<Unit> {
        says = 503; helpers.bring(Helper.Meaning); assertThat(run()).isEqualTo(ListenableWorker.Result.retry()); assertThat(now()).isEqualTo(HelperState.Waiting(0f)); says = 404; assertThat(run()).isEqualTo(ListenableWorker.Result.success()); assertThat(now()).isEqualTo(HelperState.Off(failed = Outcome.Reason.Damaged)); helpers.bring(Helper.Meaning); assertThat(now()).isEqualTo(HelperState.Waiting(0f))
        assertThat(TestListenableWorkerBuilder<FetchWorker>(context as Context).build().doWork()).isEqualTo(ListenableWorker.Result.failure())
    }
    @Test fun `it is stopped`() = runBlocking<Unit> { helpers.bring(Helper.Meaning); helpers.stop(Helper.Meaning); assertThat(now()).isEqualTo(HelperState.Off()); assertThat(work()!!.state).isEqualTo(WorkInfo.State.CANCELLED) }
    @Test fun `nothing is brought to a phone that cannot use it`() = runBlocking<Unit> { val small = StoredHelpers(shelf, catalogue, preferences, FakePhone(memory = 2_000_000_000), courier); small.bring(Helper.Meaning); assertThat(work()).isNull(); assertThat(small.state(Helper.Meaning).first()).isEqualTo(HelperState.Unfit(HelperState.Why.Phone)); assertThat(StoredHelpers(shelf, catalogue, preferences, FakePhone(language = "bg"), courier).state(Helper.Answers).first()).isEqualTo(HelperState.Unfit(HelperState.Why.Language)) }

    private val seen = FakeHelpers(HelperState.On, HelperState.On); private val notes = FakeNotes(); private val models = TestModels(mapOf("телефона" to .9f, "супа" to .75f, "снощи" to .3f))
    private fun model(test: suspend TestScope.(ModelMeaning, FileOfReadEntries, InSight) -> Unit) { val d = StandardTestDispatcher(); runTest(d) {
        val on = DiaryDispatchers(d, d); val read = FileOfReadEntries(context, on); val sight = InSight(context); val m = ModelMeaning(seen, shelf, catalogue, models, FakeWholeDiary(notes), read, sight, phone, on, backgroundScope); backgroundScope.launch { m.run() }; runCurrent(); test(m, read, sight)
    } }
    private suspend fun write(text: String, id: Long? = null) = notes.save(NoteDraft(id, text = text))!!

    @Test fun `entries are read while the diary is open, once, and found by meaning`() = model { m, read, _ ->
        val a = write("пак гледах телефона"); val b = write("супа с Ана"); val c = write("снощи"); advanceTimeBy(10_000); assertThat(models.read).isEmpty(); val screen = Robolectric.buildActivity(Activity::class.java).setup(); advanceTimeBy(10_000); assertThat(m.left.value).isEqualTo(0); assertThat(models.read).hasSize(3); assertThat(read.stamps().keys).containsExactly(a, b, c)
        assertThat(m.near("притеснения").map { it.note }).containsExactly(a); assertThat(m.near("притеснения", setOf(b)).map { it.note }).containsExactly(b); assertThat(m.near("  ")).isEmpty()
        write("супа с Ана и Иван", b); advanceTimeBy(10_000); assertThat(models.read.count { "Иван" in it }).isEqualTo(1); notes.all.value = notes.all.value.filter { it.id != a }; runCurrent(); assertThat(m.near("притеснения").map { it.note }).containsExactly(b)
        // Nobody needs it any more, so it gives its memory back, and what was read stays.
        screen.pause().stop(); runCurrent(); assertThat(models.closed).isEqualTo(models.started); assertThat(read.stamps()).hasSize(2)
    }
    @Test fun `without it nothing is found and nothing is kept`() = model { m, read, _ -> read.put(1, Read(5, listOf(byteArrayOf(1, 2), byteArrayOf(3, 4)))); read.put(2, Read(6, emptyList())); FileOfReadEntries(context, DiaryDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined)).all().let { assertThat(it.getValue(1).vectors.map { v -> v.toList() }).containsExactly(listOf<Byte>(1, 2), listOf<Byte>(3, 4)).inOrder(); assertThat(it.getValue(2).vectors).isEmpty() }; seen.states.getValue(Helper.Meaning).value = HelperState.Off(); runCurrent(); assertThat(read.stamps()).isEmpty(); assertThat(m.near("а")).isEmpty() }
    @Test fun `a hot phone rests and one that cannot start it goes on without`() = model { m, _, _ -> Robolectric.buildActivity(Activity::class.java).setup(); phone.hot = true; write("супа"); advanceTimeBy(20_000); assertThat(models.read).isEmpty(); phone.hot = false; advanceTimeBy(40_000); assertThat(models.read).hasSize(1); advanceTimeBy(60_000); models.works = false; write("телефона"); advanceTimeBy(10_000); assertThat(m.left.value).isEqualTo(1); assertThat(m.near("а")).isEmpty() }

    @Test fun `it writes while it is seen and closes when nobody needs it`() = runTest {
        val sight = InSight(context); val plus = FakePlus(true); val t = ModelTeller(seen, plus, shelf, catalogue, models, sight, phone, backgroundScope); backgroundScope.launch { t.run() }; val screen = Robolectric.buildActivity(Activity::class.java).setup(); runCurrent()
        assertThat(t.tell("r", "facts").toList()).containsExactly(Told("Едно", false), Told("Едно две", false), Told("Едно две три.", false), Told("Едно две три.", true)).inOrder(); assertThat(models.given).containsExactly("facts"); assertThat(models.closed).isEqualTo(0); advanceTimeBy(50_000); assertThat(models.closed).isEqualTo(1)
        models.between = { if (it == 2) screen.pause().stop() }; assertThat(t.tell("r", "f").toList().last()).isEqualTo(Told("Едно две", false)); runCurrent(); assertThat(models.closed).isEqualTo(2); models.between = {}
        phone.hot = true; assertThat(t.tell("r", "f").toList()).isEmpty(); phone.hot = false; models.works = false; assertThat(t.tell("r", "f").toList()).isEmpty(); plus.active.value = false; assertThat(t.ready.first()).isFalse()
    }
    @Test fun `this phone`() { ThisPhone(context).run { assertThat(language).isEqualTo("en"); assertThat(hot).isFalse(); assertThat(memory).isAtLeast(0); known } }
}
