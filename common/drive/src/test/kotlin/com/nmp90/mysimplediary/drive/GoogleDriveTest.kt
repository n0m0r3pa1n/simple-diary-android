package com.nmp90.mysimplediary.drive

import android.content.Intent
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.base.Outcome.Reason
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.InputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.concurrent.thread

/** Against a small server that speaks as Google Drive does. */
class GoogleDriveTest {
    private class Asked(val method: String, val path: String, val heads: Map<String, String>, val body: ByteArray)
    private val asked = ArrayList<Asked>(); private val files = LinkedHashMap<String, Pair<String, ByteArray>>(); private var say: (Asked) -> Pair<Int, ByteArray>? = { null }; private lateinit var server: ServerSocket
    private var key = 1; private var door: Door = Door.Open
    private val keys = object : DriveKeys { override suspend fun knock() = door to (if (door == Door.Open) "key-${key++}" else null); override suspend fun answered(data: Intent?) = data?.let { "from-screen" } }
    private val drive by lazy { GoogleDrive(keys, "http://127.0.0.1:${server.localPort}") }

    @Before fun begin() { server = ServerSocket(0, 5, java.net.InetAddress.getByName("127.0.0.1")); thread(isDaemon = true) { while (true) { val s = try { server.accept() } catch (_: java.io.IOException) { return@thread }; s.use(::answer) } } }
    @After fun end() = server.close()

    private fun line(i: InputStream): String { val b = StringBuilder(); while (true) { val c = i.read(); if (c < 0 || c == 10) return b.toString().trimEnd('\r'); b.append(c.toChar()) } }
    private fun answer(s: Socket) {
        val i = s.getInputStream().buffered(); val (method, path) = line(i).split(' ').also { if (it.size < 2) return }; val heads = generateSequence { line(i).ifEmpty { null } }.associate { it.substringBefore(": ").lowercase() to it.substringAfter(": ") }
        val length = heads["content-length"]?.toInt() ?: 0; val body = ByteArray(length); var n = 0; while (n < length) n += i.read(body, n, length - n)
        val a = Asked(method, path, heads, body); asked += a; val (code, out) = say(a) ?: usual(a); s.getOutputStream().run { write("HTTP/1.1 $code x\r\nContent-Length: ${out.size}\r\nConnection: close\r\n\r\n".encodeToByteArray()); write(out); flush() }
    }
    private fun usual(a: Asked): Pair<Int, ByteArray> = when {
        a.method == "POST" -> { val edge = a.heads.getValue("content-type").substringAfter("boundary="); val text = String(a.body, Charsets.ISO_8859_1); val parts = text.split("--$edge"); val name = Regex("\"name\":\"([^\"]+)\"").find(parts[1])!!.groupValues[1]; assertThat(parts[1]).contains("\"parents\":[\"appDataFolder\"]"); files["id${files.size + asked.size}"] = name to parts[2].substringAfter("\r\n\r\n").removeSuffix("\r\n").toByteArray(Charsets.ISO_8859_1); 200 to "{\"id\":\"x\"}".encodeToByteArray() }
        a.method == "DELETE" -> { val id = a.path.substringAfterLast('/'); (if (files.remove(id) == null) 404 else 204) to ByteArray(0) }
        "alt=media" in a.path -> files[a.path.substringAfter("files/").substringBefore('?')]?.let { 200 to it.second } ?: (404 to ByteArray(0))
        else -> { val only = Regex("name = '(.*)'").find(URLDecoder.decode(a.path, "UTF-8"))?.groupValues?.get(1); val page = if ("pageToken=two" in a.path) 1 else 0; val all = files.entries.filter { only == null || it.value.first == only }.chunked(2); 200 to ("{${if (all.size > page + 1) "\"nextPageToken\":\"two\"," else ""}\"files\":[" + all.getOrElse(page) { emptyList() }.joinToString { (id, f) -> "{\"id\":\"$id\",\"name\":\"${f.first}\",\"size\":\"${f.second.size}\",\"createdTime\":\"2026-12-14T07:12:00.000Z\"}" } + "]}").encodeToByteArray() }
    }
    private fun run(test: suspend () -> Unit) = runBlocking { test() }

    @Test fun `a file goes up whole and comes back the same`() = run {
        val bytes = ByteArray(70_000) { (it * 31).toByte() }; assertThat(drive.write("copy-1", bytes)).isEqualTo(Outcome.Done(Unit)); val f = (drive.files() as Outcome.Done).value.single(); assertThat(f.name).isEqualTo("copy-1"); assertThat(f.size).isEqualTo(70_000); assertThat(f.made).isEqualTo(1_797_232_320_000)
        assertThat((drive.read(f) as Outcome.Done).value).isEqualTo(bytes); assertThat(asked.all { it.heads["authorization"] == "Bearer key-1" }).isTrue(); assertThat(asked.filter { it.method == "GET" && "alt=" !in it.path }.all { "spaces=appDataFolder" in it.path }).isTrue()
    }
    @Test fun `a file with the same name takes the place of the old one only when it is there`() = run { drive.write("keys", byteArrayOf(1)); drive.write("keys", byteArrayOf(2)); assertThat(files.values.map { it.second.single() }).containsExactly(2.toByte()); say = { if (it.method == "POST") 500 to ByteArray(0) else null }; assertThat(drive.write("keys", byteArrayOf(3))).isEqualTo(Outcome.Failed(Reason.NoConnection)); assertThat(files.values.map { it.second.single() }).containsExactly(2.toByte()) }
    @Test fun `long lists come in pages`() = run { for (i in 1..3) files["id$i"] = "f$i" to ByteArray(i); assertThat((drive.files() as Outcome.Done).value.map { it.name }).containsExactly("f1", "f2", "f3").inOrder() }
    @Test fun `what is gone already is as good as deleted`() = run { files["a"] = "n" to ByteArray(1); assertThat(drive.delete(DriveFile("n", 1, 0, "a"))).isEqualTo(Outcome.Done(Unit)); assertThat(drive.delete(DriveFile("n", 1, 0, "a"))).isEqualTo(Outcome.Done(Unit)); assertThat(drive.read(DriveFile("n", 1, 0, "a"))).isEqualTo(Outcome.Failed(Reason.Damaged)) }
    @Test fun `an old key is changed once`() = run { drive.files(); say = { if (it.heads["authorization"] == "Bearer key-1") 401 to ByteArray(0) else null }; assertThat(drive.files()).isEqualTo(Outcome.Done(emptyList<DriveFile>())); assertThat(key).isEqualTo(3); say = { 401 to ByteArray(0) }; assertThat(drive.files()).isEqualTo(Outcome.Failed(Reason.NotAllowed)) }
    @Test fun `every trouble has its own reason`() = run {
        fun error(reason: String) = """{"error":{"code":403,"errors":[{"domain":"x","reason":"$reason"}]}}""".encodeToByteArray()
        for ((answer, why) in listOf((403 to error("storageQuotaExceeded")) to Reason.NoSpace, (403 to error("userRateLimitExceeded")) to Reason.NoConnection, (403 to error("insufficientPermissions")) to Reason.NotAllowed, (403 to ByteArray(0)) to Reason.NotAllowed, (429 to ByteArray(0)) to Reason.NoConnection, (503 to ByteArray(0)) to Reason.NoConnection, (400 to ByteArray(0)) to Reason.Damaged, (200 to "<html>".encodeToByteArray()) to Reason.Damaged, (200 to "{}".encodeToByteArray()) to Reason.Damaged)) { say = { answer }; assertWithMessage("${answer.first} ${answer.second.decodeToString()}").that(drive.files()).isEqualTo(Outcome.Failed(why)) }
        // A port where nobody listens any more. Closing our own server is not enough: on Linux it may still take one last call.
        val gone = ServerSocket(0).run { close(); localPort }; assertThat(GoogleDrive(keys, "http://127.0.0.1:$gone").files()).isEqualTo(Outcome.Failed(Reason.NoConnection))
    }
    @Test fun `the folder may be closed`() = run { door = Door.Closed(Reason.NoConnection); assertThat(drive.files()).isEqualTo(Outcome.Failed(Reason.NoConnection)); door = Door.Closed(Reason.NotAllowed); assertThat(drive.knock(null)).isEqualTo(door); assertThat(drive.files()).isEqualTo(Outcome.Failed(Reason.NotAllowed)); assertThat(drive.answered(null)).isFalse(); assertThat(asked).isEmpty() }
}
