package com.nmp90.mysimplediary.ondeviceai

import android.util.Log
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.time.measureTimedValue

/** With the real models, when somebody has put them on the phone: `adb push model.litertlm /data/local/tmp/ai/`. Without them there is nothing to try. */
class EnginesOnAPhoneTest {
    private val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
    private fun model(name: String): File { val there = File("/data/local/tmp/ai/$name"); assumeTrue("no $name", there.canRead()); return File(context.noBackupFilesDir, name).also { if (it.length() != there.length()) there.copyTo(it, overwrite = true) } }

    @Test fun whatMeansTheSameIsClose() = runBlocking {
        val (reader, start) = measureTimedValue { LiteEngines().reader(model("reader.litertlm"))!! }
        reader.use { r ->
            suspend fun near(a: String, b: String) = r.read(a).zip(r.read(b)) { x, y -> (x * y).toDouble() }.sum()
            val work = near("worried about work", "The release slipped and I kept checking my phone in bed."); val soup = near("worried about work", "Soup with Ana and a long walk home.")
            val one = measureTimedValue { r.read("Спах до късно и отидох на дълга разходка в парка, а после кафе с Ана.") }
            Log.i("Speed", "reader starts in $start, reads an entry in ${one.duration}, ${one.value.size} numbers"); assertWithMessage("$work and $soup").that(work).isGreaterThan(soup); assertThat(one.value.sumOf { (it * it).toDouble() }).isWithin(.01).of(1.0)
        }
    }
    @Test fun whatIsNotAModelIsRefused() = runBlocking { val f = File(context.cacheDir, "bad.litertlm").apply { writeText("not a model") }; assertThat(LiteEngines().reader(f)).isNull(); assertThat(LiteEngines().writer(f)).isNull() }
    @Test fun itWritesFromWhatItIsGiven() = runBlocking { LiteEngines().writer(model("writer.litertlm"))!!.use { w -> val (said, took) = measureTimedValue { w.write("Answer with one word.", "Ana brought soup. What did Ana bring?").toList().joinToString("") }; Log.i("Speed", "writer said \"$said\" in $took"); assertThat(said.lowercase()).contains("soup") } }
}
