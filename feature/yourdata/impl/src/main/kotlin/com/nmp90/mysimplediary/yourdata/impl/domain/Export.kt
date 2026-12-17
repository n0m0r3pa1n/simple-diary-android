package com.nmp90.mysimplediary.yourdata.impl.domain

import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.photoOfBackground
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class Format { Markdown, Json }

/** Puts the whole diary into one file at the place the person chose. [progress] goes from 0 to 1. Half a file is never left behind. */
interface Exporter { suspend fun export(address: String, format: Format, progress: (Float) -> Unit): Outcome<Unit> }

/** The texts of the files. Where photos are, the links lead to them in the folder beside. */
internal object Papers {
    fun fileOf(day: LocalDate) = "${day.year}/$day.md"
    /** What the person wrote is left as it was; only the links to photos change, so that other programs find them. */
    private fun linked(text: String, folder: String) = text.lineSequence().joinToString("\n") { line -> Markdown.photo(line)?.let { (id, words) -> "![$words]($folder/$id.jpg)" } ?: line }
    fun photosIn(notes: List<Note>): List<String> = notes.flatMap { n -> n.text.lineSequence().mapNotNull { Markdown.photo(it)?.first } + listOfNotNull(photoOfBackground(n.background)) }.distinct()

    /** [says] is how something was in words, such as "Sleep: good". */
    fun day(title: String, notes: List<Note>, says: (Note) -> String?): String = buildString {
        append("# ").append(title).append("\n")
        for (n in notes) {
            append("\n---\n\n"); val head = listOfNotNull(n.time?.let { "**${it.toString().take(5)}**" }, says(n), n.tags.joinToString(" ").ifEmpty { null }); if (head.isNotEmpty()) append(head.joinToString(" · ")).append("\n\n")
            if (n.text.isNotBlank()) append(linked(n.text, "../photos").trimEnd()).append("\n")
        }
    }

    @Serializable internal class Book(val format: String = "my-simple-diary", val version: Int = 1, val exported: String, val entries: List<Entry>, val tracked: List<Tracked>)
    @Serializable internal class Entry(val id: String, val day: String, val time: String? = null, val text: String, val tags: List<String>, val tracked: String? = null, val level: Int? = null, val background: String? = null, val font: String? = null, val keptInSight: Boolean = false, val changed: String)
    @Serializable internal class Tracked(val id: String, val name: String, val character: String, val color: Int)
    private val pretty = Json { prettyPrint = true; encodeDefaults = true; explicitNulls = false }
    fun json(notes: List<Note>, tracked: List<Tracked>, now: String): String = pretty.encodeToString(Book.serializer(), Book(exported = now, tracked = tracked, entries = notes.map { n -> Entry(n.uuid, "${n.day}", n.time?.toString(), linked(n.text, "photos"), n.tags, n.track?.tracker, n.track?.level, n.background, n.font, n.pinned, "${n.changed}") }))
}
