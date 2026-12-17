package com.nmp90.mysimplediary.richtext

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.text
import com.nmp90.mysimplediary.ui.timeText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Who shows how something was: the character of what is tracked, with one of its five faces. */
@Immutable data class Shown(val name: Words, val character: String, val tint: Int, val level: Int)

/** An entry as lists show it: enough to recognise it, the same in the journal, in a day and on the page of a tag. */
@Immutable data class EntryBrief(val id: Long, val day: LocalDate, val time: LocalTime?, val title: String?, val body: String, val shown: Shown?, val tags: List<String>, val backdrop: Backdrop?, val font: EntryFont, val photo: String?) {
    companion object {
        fun of(id: Long, day: LocalDate, time: LocalTime?, text: String, shown: Shown?, tags: List<String>, background: String?, font: String?, photoPath: (String) -> String?): EntryBrief =
            EntryBrief(id, day, time, Markdown.title(text), Markdown.body(text), shown, tags, Backdrop.of(background), EntryFont.of(font), text.lineSequence().firstNotNullOfOrNull { Markdown.photo(it)?.first }?.let(photoPath))
    }
}

private const val SMALL = 15

/** The face and its words: "Food, good". */
@Composable fun Shown.said(): String = stringResource(R.string.richtext_shown, name.text(), Level.of(level)?.let { stringResource(it.title).lowercase() }.orEmpty())
@Composable fun ShownFace(shown: Shown, size: Int = 46, alone: Boolean = false, modifier: Modifier = Modifier) = Face(Character.of(shown.character) ?: Character.Cat, Level.of(shown.level) ?: Level.Okay, modifier, shown.tint, size.dp, if (alone) shown.said() else null)

/** One entry in a list. Its tags lead to their own pages. */
@Composable fun EntryLine(entry: EntryBrief, onOpen: () -> Unit, onTag: ((String) -> Unit)?, modifier: Modifier = Modifier) {
    val inks = Inks.on(entry.backdrop)
    Column(modifier) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(top = 13.dp, bottom = if (entry.tags.isEmpty() || onTag == null) 14.dp else 4.dp), Arrangement.spacedBy(12.dp)) {
            entry.shown?.let { ShownFace(it) }
            Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                val head = entry.title ?: entry.shown?.said()
                if (head != null) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text(head, Modifier.weight(1f).alignByBaseline(), color = inks.text, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis); Time(entry, inks, Modifier.alignByBaseline()) }
                if (entry.body.isNotBlank()) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { EntryText(entry.body, Modifier.weight(1f), entry.font, SMALL, inks, compact = true, upTo = 4, rows = 3); if (head == null) Time(entry, inks, Modifier.padding(top = 4.dp)) }
                entry.photo?.let { Box(Modifier.padding(top = 4.dp).size(96.dp, 64.dp)) { EntryPhoto(it, "", inks, height = 52) } }
            }
        }
        if (onTag != null && entry.tags.isNotEmpty()) FlowRow(Modifier.padding(start = if (entry.shown == null) 0.dp else 58.dp, bottom = 2.dp), Arrangement.spacedBy(12.dp)) {
            for (t in entry.tags) Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button) { onTag(t) }, Alignment.CenterStart) { Text(t, color = if (entry.backdrop == null) MaterialTheme.colorScheme.primary else inks.text, style = MaterialTheme.typography.labelMedium) }
        }
    }
}

@Composable private fun Time(entry: EntryBrief, inks: Inks, modifier: Modifier) { entry.time?.let { Text(timeText(it), modifier, color = inks.quiet, style = MaterialTheme.typography.bodySmall) } }

/** An entry as a card of its own. On a backdrop the card is a piece of it, with the picture above the words. */
@Composable fun EntryCard(entry: EntryBrief, onOpen: () -> Unit, onTag: ((String) -> Unit)?, modifier: Modifier = Modifier) {
    val b = entry.backdrop
    Surface(modifier.fillMaxWidth(), RoundedCornerShape(24.dp), b?.paper ?: MaterialTheme.colorScheme.surfaceContainerLowest, if (b == null) MaterialTheme.colorScheme.onSurface else Color.Unspecified, shadowElevation = 1.dp) {
        Column { if (b != null && b !is Backdrop.Plain) BackdropImage(b, Modifier.fillMaxWidth().height(112.dp), tiny = true); EntryLine(entry, onOpen, onTag, Modifier.padding(horizontal = 18.dp)) }
    }
}

/** The faces of a whole day, for the line above it. */
@Composable fun DayFaces(faces: List<Shown>, modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(4.dp)) { for (f in faces) ShownFace(f, 36, alone = true) }

/** The entries of one day, one under another. Those on a backdrop are cards of their own; the others share one. */
@Composable fun EntryLines(entries: List<EntryBrief>, onOpen: (Long) -> Unit, onTag: ((String) -> Unit)?, modifier: Modifier = Modifier) = Column(modifier, Arrangement.spacedBy(10.dp)) {
    val groups = ArrayList<MutableList<EntryBrief>>(); for (e in entries) if (e.backdrop != null || groups.isEmpty() || groups.last().last().backdrop != null) groups += mutableListOf(e) else groups.last() += e
    for (g in groups) if (g.first().backdrop != null) EntryCard(g.first(), { onOpen(g.first().id) }, onTag)
        else Surface(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) { Column(Modifier.padding(horizontal = 18.dp)) { g.forEachIndexed { i, e -> if (i > 0) HorizontalDivider(color = Diary.colors.hairline); EntryLine(e, { onOpen(e.id) }, onTag) } } }
}
