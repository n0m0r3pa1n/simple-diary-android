package com.nmp90.mysimplediary.ai.impl.data

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.ai.impl.domain.Closeness
import com.nmp90.mysimplediary.ai.impl.domain.Read
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.ondeviceai.LiteEngines
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.time.Instant

/**
 * The same questions for every model, so that two of them can be compared. Run it when a model, [RULES] or [Closeness] changes:
 * `adb push reader.litertlm /data/local/tmp/ai/`, the same for `writer.litertlm`, and read the log under "Trial". Without the files there is nothing to try.
 * The diaries are made up.
 */
class TrialOfModelsTest {
    private val ins = InstrumentationRegistry.getInstrumentation()
    private fun table(name: String) = ins.context.assets.open("trial/$name.tsv").bufferedReader().readLines().filter { it.isNotBlank() }.map { it.split('\t') }
    private fun model(name: String): File { val there = File("/data/local/tmp/ai/$name"); assumeTrue("no $name", there.canRead()); return File(ins.targetContext.noBackupFilesDir, name).also { if (it.length() != there.length()) there.copyTo(it, overwrite = true) } }
    private val moods = listOf("awful", "bad", "okay", "good", "great")

    @Test fun entriesAreFound() = runBlocking<Unit> { LiteEngines().reader(model("reader.litertlm"))!!.use { reader ->
        for ((language, enough) in listOf("bg" to 28, "en" to 19)) {
            val read = table("diary-$language").associate { (day, _, title, _, text) -> val d = LocalDate.parse(day); d.toEpochDays() to Read(0, Closeness.texts(Note(0, d, null, "# $title\n$text", changed = Instant.fromEpochMilliseconds(0))).map { Closeness.small(reader.read(it)) }) }
            val asked = table("find-$language"); var first = 0; var among = 0
            for ((question, right) in asked) { val days = right.split(',').map { LocalDate.parse(it).toEpochDays() }; val at = Closeness.rank(reader.read(Closeness.question(question)), read, null, 3).indexOfFirst { it.note in days }; if (at == 0) first++; if (at >= 0) among++ else Log.i("Trial", "$language missed: $question") }
            Log.i("Trial", "$language: $among of ${asked.size} among the first three, $first first"); assertWithMessage(language).that(among).isAtLeast(enough)
        }
    } }

    @Test fun answersKeepToTheEntries() = runBlocking<Unit> { LiteEngines().writer(model("writer.litertlm"))!!.use { writer ->
        val diary = table("diary-en"); val asked = table("ask-en"); var right = 0
        for ((name, from, to, question, must, mustNot) in asked.map(::Case)) {
            val facts = "My diary entries:\n\n" + diary.filter { it[0] in from..to }.joinToString("") { (day, mood, title, _, text) -> val d = LocalDate.parse(day); "[${d.dayOfWeek.name.lowercase()}, ${d.day} ${d.month.name.lowercase()} ${d.year}, mood: ${moods[mood.toInt()]}]\n$title. $text\n\n" } + question
            val said = writer.write(RULES, facts).toList().joinToString("").trim(); val low = said.lowercase().replace('’', '\''); val good = must.any { it in low } && mustNot.none { it in low }; if (good) right++; Log.i("Trial", "${if (good) "right" else "WRONG"} $name: $said")
        }
        Log.i("Trial", "$right of ${asked.size} answers"); assertWithMessage("answers").that(right).isAtLeast(ENOUGH)
    } }
    private class Case(private val line: List<String>) { operator fun component1() = line[0]; operator fun component2() = line[1]; operator fun component3() = line[2]; operator fun component4() = line[3]; operator fun component5() = line[4].split(','); operator fun component6() = line[5].split(',') }
    private companion object { /** Gemma 4 E2B had all 7 on 17.12.2026. */ const val ENOUGH = 6 }
}
