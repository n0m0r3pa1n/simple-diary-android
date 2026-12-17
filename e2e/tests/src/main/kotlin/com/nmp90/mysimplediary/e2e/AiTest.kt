package com.nmp90.mysimplediary.e2e

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/** AI on the phone. The models are played by the app of the tests; bringing them, reading the entries and everything on the screen are real. */
class AiTest {
    @get:Rule val phone = Phone(); private val files = Files()
    private fun write(text: String) { phone.press("What happened today?"); phone.write(text); phone.press("Save"); phone.see("What happened today?") }
    private fun start() { phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?") }
    private fun settings() { phone.press("Settings"); phone.press("AI on your phone"); phone.see("A quiet reader that lives on your phone") }
    private fun bring(what: String) { phone.pressPicture("Download: $what"); phone.seePicture("Remove: $what", WIFI) }
    private fun home() { phone.back(); phone.press("Journal"); phone.see("What happened today?") }
    private val given get() = phone.tell("given")
    /** A phone needs time to find its Wi-Fi again after a test has turned it off, and Android time to notice. */
    private companion object { const val WIFI = 120_000L }
    @Before fun begin() { files.open(); start() }
    @After fun end() { files.close(); phone.shell("svc wifi enable"); phone.shell("svc data enable") }

    @Test fun aModelComesOnlyOverWifiAndGoesOnFromWhereItStopped() {
        settings(); phone.shell("svc wifi disable"); Thread.sleep(2_000); phone.pressPicture("Download: Search by meaning"); phone.see("Waiting for Wi-Fi. It goes on by itself."); Thread.sleep(3_000); assertThat(files.asked).isEmpty()
        // In the middle the connection is lost.
        files.most = 1_200_000; phone.shell("svc wifi enable"); files.wait(1); files.most = Int.MAX_VALUE; phone.seePicture("Remove: Search by meaning", WIFI); assertWithMessage("${files.asked}").that(files.asked.drop(1).any { it > 0 }).isTrue()
        phone.stop(); phone.open(); phone.press("Settings"); phone.see("Search by meaning is on"); phone.press("AI on your phone"); assertThat(phone.tell("files")).contains("reader.litertlm"); phone.pressPicture("Remove: Search by meaning"); phone.press("Remove it"); phone.seePicture("Download: Search by meaning"); assertThat(phone.tell("files")).doesNotContain("reader.litertlm")
    }

    @Test fun anEntryIsFoundByWhatItMeans() {
        write("# Late again\nI kept checking my phone in bed."); write("# Dinner\nSoup with Ana."); write("so worried today"); settings(); bring("Search by meaning"); home(); phone.pressPicture("Search entries")
        phone.write("worried"); phone.see("1 entry"); phone.see("Close in meaning"); phone.see("Late again"); assertThat(phone.sees("Dinner")).isFalse(); phone.write("lay awake"); phone.see("These sound like it"); phone.press("Late again"); phone.page(); phone.pressPicture("More"); phone.press("Delete entry"); phone.see("These sound like it"); assertThat(phone.sees("Late again")).isFalse()
    }

    @Test fun theAnswerStandsOnlyOnWhatWasChosen() {
        phone.shop("owned"); write("The release slipped #work"); write("My secret #private"); write("Soup with @Ana"); phone.press("Settings"); phone.press("Restore purchase"); phone.see("It is yours. Thank you."); phone.press("Back to my diary"); phone.press("Settings"); phone.press("AI on your phone"); bring("Answers and look-backs"); phone.press("Ask your diary")
        phone.press("Your whole diary"); phone.press("#work"); phone.back(); phone.write("How did I feel this week?"); phone.pressPicture("Ask"); phone.see("You wrote 1 entry."); phone.see("From your entries, written by AI on this phone. It can be wrong."); assertThat(given).contains("The release slipped"); assertThat(given).doesNotContain("secret"); assertThat(given).doesNotContain("Soup")
        // Kept, it is an entry like any other.
        phone.press("Keep in my diary"); phone.see("Save"); assertThat(phone.written).startsWith("# How did I feel this week?\nYou wrote 1 entry."); phone.press("Save"); phone.see("You wrote 1 entry."); phone.back(); phone.back(); phone.back(); phone.press("Journal"); phone.see("How did I feel this week?")
    }

    @Test fun withoutAModelAndWithoutEntriesNothingIsMadeUp() {
        write("# Late again\nThe release slipped."); phone.press("Settings"); phone.press("AI on your phone"); phone.press("Ask your diary"); phone.write("What happened today?"); phone.pressPicture("Ask"); phone.see("Counted and found in your entries, without AI."); phone.see("Late again"); phone.write("dragons"); phone.pressPicture("Ask"); phone.see("I can't find this in your entries."); assertThat(given).isEmpty()
        phone.back(); phone.see("Sum up my week"); phone.back()
        phone.shop("owned"); phone.back(); phone.press("Restore purchase"); phone.press("Back to my diary"); phone.press("Settings"); phone.press("AI on your phone"); bring("Answers and look-backs"); phone.press("Ask your diary"); phone.write("dragons"); phone.pressPicture("Ask"); phone.see("I can't find this in your entries."); assertThat(given).isEmpty()
    }
}

/** What stands for the place the models come from: three megabytes that can be cut in the middle. [asked] is from where each was asked to begin. */
private class Files {
    val asked = java.util.Collections.synchronizedList(ArrayList<Int>()); @Volatile var most = Int.MAX_VALUE; private var door: ServerSocket? = null
    private val bytes = ByteArray(3_000_000) { (it * 31 % 251).toByte() }
    fun open() { val d = ServerSocket(18765, 8, InetAddress.getByName("127.0.0.1")); door = d; thread(isDaemon = true) { while (!d.isClosed) { val s = runCatching { d.accept() }.getOrNull() ?: break; thread(isDaemon = true) { runCatching { s.use(::serve) } } } } }
    fun close() { door?.close() }
    fun wait(n: Int) { val end = System.currentTimeMillis() + 120_000; while (asked.size < n) { check(System.currentTimeMillis() < end) { "nobody asked for the file" }; Thread.sleep(50) }; Thread.sleep(500) }
    private fun serve(s: Socket) {
        val head = s.getInputStream().bufferedReader().run { generateSequence { readLine() }.takeWhile { it.isNotEmpty() }.toList() }; val from = head.firstOrNull { it.startsWith("Range:", ignoreCase = true) }?.substringAfter('=')?.substringBefore('-')?.trim()?.toInt() ?: 0; asked += from
        val left = bytes.size - from; s.getOutputStream().run { write("HTTP/1.1 ${if (from > 0) "206 Partial Content" else "200 OK"}\r\nContent-Length: $left\r\nConnection: close\r\n\r\n".toByteArray()); write(bytes, from, minOf(left, most)); flush() }
    }
}
