package com.nmp90.mysimplediary.editor.impl.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.editor.impl.R
import com.nmp90.mysimplediary.notes.api.domain.TrashRepository
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.SheetPage
import com.nmp90.mysimplediary.ui.dayText
import com.nmp90.mysimplediary.ui.firstWeekday
import com.nmp90.mysimplediary.ui.weekdayText
import com.nmp90.mysimplediary.ui.monthText
import com.nmp90.mysimplediary.ui.timeText
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import java.time.DayOfWeek

/** Every tag the diary knows, to press, and a field for a new one. [onAdd] says whether there was a name in what was typed. */
@Composable internal fun TagsSheet(tags: List<String>, inText: Set<String>, known: List<String>, onToggle: (String) -> Unit, onAdd: (String) -> Boolean, onDone: () -> Unit) {
    // The order does not change while the sheet is open, so nothing moves away from under the finger.
    val first = rememberSaveable { (tags + known).distinct().sortedBy { it.startsWith("@") } }; var typed by rememberSaveable { mutableStateOf("") }
    fun add() { if (typed.isNotBlank() && onAdd(typed)) typed = "" }
    SheetPage(stringResource(R.string.editor_tags)) {
        val all = (first + tags).distinct()
        if (all.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { for (t in all) Tag(t, t in tags, t !in inText) { onToggle(t) } }
        if (inText.isNotEmpty()) Text(stringResource(R.string.editor_in_text), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        val none = Color.Transparent; val paper = MaterialTheme.colorScheme.surfaceContainer
        TextField(typed, { typed = it.replace("\n", "") }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.editor_new_tag)) }, shape = RoundedCornerShape(20.dp), singleLine = true,
            trailingIcon = { IconButton(::add, Modifier.size(48.dp)) { Icon(DiaryIcons.Plus, stringResource(R.string.editor_add)) } }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
            colors = TextFieldDefaults.colors(focusedContainerColor = paper, unfocusedContainerColor = paper, focusedIndicatorColor = none, unfocusedIndicatorColor = none))
        MainButton(stringResource(R.string.editor_done), { add(); onDone() })
    }
}

@Composable private fun Tag(name: String, on: Boolean, free: Boolean, onToggle: () -> Unit) =
    Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).toggleable(on, enabled = free, role = Role.Checkbox) { onToggle() }, Alignment.Center) {
        Surface(shape = CircleShape, color = if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest, contentColor = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
            Text(name, Modifier.padding(horizontal = 16.dp, vertical = 11.dp), style = MaterialTheme.typography.labelMedium)
        }
    }

/** What is done rarely. An entry with nothing in it can only be dressed. */
@Composable internal fun EntrySheet(blank: Boolean, pinned: Boolean, onBackground: () -> Unit, onFont: () -> Unit, onPin: () -> Unit, onVersions: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit) = SheetPage(stringResource(R.string.editor_this_entry)) {
    Column {
        DiaryRow(stringResource(R.string.editor_background), detail = stringResource(R.string.editor_background_detail), icon = DiaryIcons.Picture, onClick = onBackground)
        DiaryRow(stringResource(R.string.editor_font), icon = DiaryIcons.Letter, divided = true, onClick = onFont)
        if (!blank) {
            DiaryRow(stringResource(if (pinned) R.string.editor_unpin else R.string.editor_pin), detail = if (pinned) null else stringResource(R.string.editor_pin_detail), icon = DiaryIcons.Pin, divided = true, onClick = onPin, arrow = false)
            DiaryRow(stringResource(R.string.versions_title), detail = stringResource(R.string.versions_detail), icon = DiaryIcons.Recent, divided = true, onClick = onVersions)
            DiaryRow(stringResource(R.string.editor_share), icon = DiaryIcons.Share, divided = true, onClick = onShare, arrow = false)
            DiaryRow(stringResource(R.string.editor_delete), detail = stringResource(R.string.editor_delete_detail, TrashRepository.DAYS), icon = DiaryIcons.Delete, divided = true, onClick = onDelete, arrow = false, color = MaterialTheme.colorScheme.error)
        }
    }
}

/** The month of the entry. Days that have not come yet cannot be chosen. */
@Composable internal fun DaySheet(day: LocalDate, today: LocalDate, time: LocalTime?, onPick: (LocalDate) -> Unit, onDone: () -> Unit) {
    var back by rememberSaveable { mutableIntStateOf(0) }
    val month = LocalDate(day.year, day.month, 1).minus(back, DateTimeUnit.MONTH); val last = LocalDate(today.year, today.month, 1)
    SheetPage(stringResource(R.string.editor_when)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(monthText(month), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (time != null) Text(timeText(time), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            IconButton({ back++ }, Modifier.size(48.dp)) { Icon(DiaryIcons.Earlier, stringResource(R.string.editor_earlier)) }
            IconButton({ back-- }, Modifier.size(48.dp), enabled = month < last) { Icon(DiaryIcons.Next, stringResource(R.string.editor_later)) }
        }
        val begins = firstWeekday()
        Column {
            Row(Modifier.clearAndSetSemantics {}) { for (i in 0..6) Text(weekdayText(begins.plus(i.toLong())), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) }
            val before = (DayOfWeek.of(month.dayOfWeek.isoDayNumber).value - begins.value + 7) % 7; val days = month.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
            for (week in (List<Int?>(before) { null } + (1..days)).chunked(7)) Row { for (d in week) if (d == null) Box(Modifier.weight(1f)) else LocalDate(month.year, month.month, d).let { Day(it, it == day, it <= today, Modifier.weight(1f)) { back = 0; onPick(it) } }; repeat(7 - week.size) { Box(Modifier.weight(1f)) } }
        }
        MainButton(stringResource(R.string.editor_done), onDone)
    }
}

@Composable private fun Day(day: LocalDate, on: Boolean, come: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val name = dayText(day, year = true)
    Box(modifier.heightIn(min = 48.dp).clip(CircleShape).selectable(on, enabled = come, role = Role.RadioButton, onClick = onPick).semantics(mergeDescendants = true) { contentDescription = name }, Alignment.Center) {
        Box(Modifier.size(42.dp).background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape), Alignment.Center) {
            Text("${day.day}", Modifier.clearAndSetSemantics {}, color = if (on) MaterialTheme.colorScheme.onPrimary else if (come) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .5f), style = MaterialTheme.typography.labelMedium, softWrap = false)
        }
    }
}

/** The words under a photo, and the way to take it out of the entry. */
@Composable internal fun PhotoSheet(words: String, onDone: (String) -> Unit, onRemove: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf(words) }; val none = Color.Transparent; val paper = MaterialTheme.colorScheme.surfaceContainer
    SheetPage(stringResource(R.string.editor_this_photo)) {
        TextField(typed, { typed = it.replace("\n", " ") }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.editor_photo_words)) }, shape = RoundedCornerShape(20.dp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { onDone(typed) }),
            colors = TextFieldDefaults.colors(focusedContainerColor = paper, unfocusedContainerColor = paper, focusedIndicatorColor = none, unfocusedIndicatorColor = none))
        DiaryRow(stringResource(R.string.editor_photo_remove), icon = DiaryIcons.Delete, onClick = onRemove, arrow = false, color = MaterialTheme.colorScheme.error)
        MainButton(stringResource(R.string.editor_done), { onDone(typed) })
    }
}
