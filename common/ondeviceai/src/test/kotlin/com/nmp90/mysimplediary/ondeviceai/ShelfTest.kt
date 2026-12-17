package com.nmp90.mysimplediary.ondeviceai

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.Outcome
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.InetSocketAddress
import java.security.MessageDigest
import java.util.concurrent.Executors
import kotlin.random.Random

class ShelfTest {
    @get:Rule val temp = TemporaryFolder()
    private val model = Random(1).nextBytes(900_000); private val asked = ArrayList<String?>(); private var resumes = true; private var says = 200; private var cut: Int? = null; private var slow = false; private var sent = model
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { executor = Executors.newCachedThreadPool { Thread(it).apply { isDaemon = true } }
        createContext("/model") { x ->
            val range = x.requestHeaders.getFirst("Range"); synchronized(asked) { asked += range }; val from = if (resumes) range?.substringAfter('=')?.substringBefore('-')?.toInt() ?: 0 else 0
            if (says != 200) { x.sendResponseHeaders(says, -1); x.close(); return@createContext }
            val part = sent.copyOfRange(from, sent.size); x.sendResponseHeaders(if (from > 0) 206 else 200, part.size.toLong()); val most = cut ?: part.size
            try { x.responseBody.let { o -> for (i in 0 until most step 10_000) { o.write(part, i, minOf(10_000, most - i)); if (slow) { o.flush(); Thread.sleep(20) } }; o.flush() } } catch (_: java.io.IOException) { }
            x.close()
        } }
    private val w get() = Weights("m.litertlm", "http://127.0.0.1:${server.address.port}/model", model.size.toLong(), MessageDigest.getInstance("SHA-256").digest(model).joinToString("") { "%02x".format(it) })
    private val folder by lazy { File(temp.root, "models") }
    private fun shelf(room: Long = Long.MAX_VALUE) = Shelf(folder, Dispatchers.IO) { room }
    @Before fun begin() = server.start()
    @After fun end() = server.stop(0)

    @Test fun `it comes once and is what it should be`() = runBlocking<Unit> { val s = shelf(); assertThat(s.state(w).value).isEqualTo(OnShelf.Missing()); assertThat(s.bring(w)).isEqualTo(Outcome.Done(Unit)); assertThat(s.state(w).value).isEqualTo(OnShelf.Ready); assertThat(s.file(w).readBytes()).isEqualTo(model); s.bring(w); assertThat(asked).hasSize(1); assertThat(shelf().state(w).value).isEqualTo(OnShelf.Ready) }
    @Test fun `it goes on from where the connection was lost`() = runBlocking<Unit> {
        cut = 300_000; val s = shelf(); assertThat(s.bring(w)).isEqualTo(Outcome.Failed(Outcome.Reason.NoConnection)); val here = (s.state(w).value as OnShelf.Missing).here; assertThat(here).isGreaterThan(0)
        cut = null; assertThat(shelf().bring(w)).isEqualTo(Outcome.Done(Unit)); assertThat(asked).containsExactly(null, "bytes=$here-").inOrder(); assertThat(s.file(w).readBytes()).isEqualTo(model)
    }
    @Test fun `a server that cannot go on begins again`() = runBlocking<Unit> { cut = 300_000; val s = shelf(); s.bring(w); cut = null; resumes = false; assertThat(s.bring(w)).isEqualTo(Outcome.Done(Unit)); assertThat(s.file(w).readBytes()).isEqualTo(model) }
    @Test fun `when it is stopped what has come stays`() = runBlocking<Unit> { slow = true; val s = shelf(); val job = launch(Dispatchers.IO) { s.bring(w) }; s.state(w).first { it is OnShelf.Coming && it.here > 100_000 }; job.cancel(); job.join(); assertThat((s.state(w).value as OnShelf.Missing).here).isGreaterThan(100_000); slow = false; assertThat(s.bring(w)).isEqualTo(Outcome.Done(Unit)) }
    @Test fun `something else is thrown away`() = runBlocking<Unit> { sent = model.copyOf().also { it[500_000] = (it[500_000] + 1).toByte() }; val s = shelf(); assertThat(s.bring(w)).isEqualTo(Outcome.Failed(Outcome.Reason.Damaged)); assertThat(s.state(w).value).isEqualTo(OnShelf.Missing()); sent = model + byteArrayOf(1); assertThat(s.bring(w)).isEqualTo(Outcome.Failed(Outcome.Reason.Damaged)) }
    @Test fun `a phone without room does not begin`() = runBlocking<Unit> { assertThat(shelf(room = 1_000_000).bring(w)).isEqualTo(Outcome.Failed(Outcome.Reason.NoSpace)); assertThat(asked).isEmpty() }
    @Test fun `what the server says`() = runBlocking<Unit> { val s = shelf(); says = 503; assertThat(s.bring(w)).isEqualTo(Outcome.Failed(Outcome.Reason.NoConnection)); says = 404; assertThat(s.bring(w)).isEqualTo(Outcome.Failed(Outcome.Reason.Damaged)); server.stop(0); says = 200; assertThat(s.bring(w)).isEqualTo(Outcome.Failed(Outcome.Reason.NoConnection)) }
    @Test fun `nothing is left of it when it is removed`() = runBlocking<Unit> { val s = shelf(); s.bring(w); File(folder, "${w.name}_1.cache").writeText("x"); File(folder, "other").writeText("y"); s.remove(w); assertThat(s.state(w).value).isEqualTo(OnShelf.Missing()); assertThat(folder.list()).asList().containsExactly("other") }
    @Test fun `vectors get the length one`() { assertThat(unit(floatArrayOf(3f, 4f))).isEqualTo(floatArrayOf(.6f, .8f)); assertThat(unit(floatArrayOf(0f, 0f))).isEqualTo(floatArrayOf(0f, 0f)) }
}
