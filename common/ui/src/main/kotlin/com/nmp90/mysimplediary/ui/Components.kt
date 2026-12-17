package com.nmp90.mysimplediary.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.base.Words

/** The same words where there is no composition of ours: in a notification or the widget. Hours are left to those. */
fun Words.text(context: Context): String = when (this) { is Words.Plain -> text; is Words.Time -> time.toString(); is Words.Together -> parts.joinToString(", ") { it.text(context) }; is Words.Res -> context.getString(id, *args.map { if (it is Words) it.text(context) else it }.toTypedArray())
    is Words.Many -> context.resources.getQuantityString(id, count, *args.map { if (it is Words) it.text(context) else it }.toTypedArray()); is Words.Weekday -> weekdayIn(day, context.resources.configuration.locales[0]); is Words.Day -> dayIn(day, context.resources.configuration.locales[0]) }

@Composable fun Words.text(): String = when (this) { is Words.Plain -> text; is Words.Time -> timeText(time); is Words.Together -> parts.map { it.text() }.joinToString(", "); is Words.Res -> stringResource(id, *args.map { if (it is Words) it.text() else it }.toTypedArray())
    is Words.Many -> pluralStringResource(id, count, *args.map { if (it is Words) it.text() else it }.toTypedArray()); is Words.Weekday -> weekdayIn(day, LocalConfiguration.current.locales[0]); is Words.Day -> dayIn(day, LocalConfiguration.current.locales[0]) }

@Composable fun DiaryCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Surface(modifier.fillMaxWidth(), RoundedCornerShape(24.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) { Column(Modifier.padding(horizontal = 16.dp, vertical = 2.dp), content = content) }

@Composable fun SectionTitle(text: String, modifier: Modifier = Modifier) = Text(text, modifier.padding(start = 4.dp, top = 6.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium)

/** One line of a list: opens something, or is switched on and off as a whole. */
@Composable fun DiaryRow(title: String, modifier: Modifier = Modifier, detail: String? = null, icon: ImageVector? = null, divided: Boolean = false, onClick: (() -> Unit)? = null, checked: Boolean? = null, onChecked: (Boolean) -> Unit = {}, arrow: Boolean = true, color: Color = Color.Unspecified, end: @Composable RowScope.() -> Unit = {}) {
    if (divided) HorizontalDivider(color = Diary.colors.hairline)
    val press = when {
        checked != null -> Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChecked)
        onClick != null -> Modifier.clickable(role = Role.Button, onClick = onClick)
        else -> Modifier
    }
    Row(modifier.fillMaxWidth().then(press).heightIn(min = 66.dp).padding(vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        if (icon != null) Icon(icon, null, Modifier.size(24.dp), if (color.isSpecified) color else MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
            Text(title, color = color, style = MaterialTheme.typography.titleSmall)
            if (!detail.isNullOrEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        end()
        if (checked != null) Switch(checked, null) else if (onClick != null && arrow) Icon(DiaryIcons.Next, null, Modifier.size(20.dp))
    }
}

/** One short word beside something, such as that it comes with Plus. */
@Composable fun Badge(text: String, modifier: Modifier = Modifier) = Surface(modifier, RoundedCornerShape(7.dp), MaterialTheme.colorScheme.tertiary) { Text(text, Modifier.padding(horizontal = 7.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall) }

/** A few words of which one is chosen. With large letters many of them stand in two rows, so that no word is cut. */
@Composable fun <T> ChoiceBar(options: List<T>, chosen: T, onChoose: (T) -> Unit, modifier: Modifier = Modifier, label: @Composable (T) -> String) {
    // Long words get more of a row when there is little of it.
    val large = LocalDensity.current.fontScale > 1.3f; val perRow = if (large && options.size > 3) 2 else options.size
    Surface(modifier.fillMaxWidth(), RoundedCornerShape(26.dp), MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(4.dp).selectableGroup(), Arrangement.spacedBy(4.dp)) {
            for (row in options.chunked(perRow)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { for (o in row) { val words = label(o); Choice(o == chosen, words, { onChoose(o) }, Modifier.weight(if (large) words.length.coerceAtLeast(4).toFloat() else 1f)) } }
        }
    }
}

@Composable private fun Choice(on: Boolean, label: String, onPick: () -> Unit, modifier: Modifier) =
    Box(modifier.clip(RoundedCornerShape(22.dp)).background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).selectable(on, role = Role.RadioButton, onClick = onPick).heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 10.dp), Alignment.Center) {
        Text(label, color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }

/** The dot before a choice. The whole choice is pressed, not the dot. */
@Composable fun ChoiceDot(on: Boolean, modifier: Modifier = Modifier) {
    val line = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier.size(20.dp).background(line, CircleShape), Alignment.Center) { Box(Modifier.size(if (on) 8.dp else 16.dp).background(if (on) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)) }
}

@Composable fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 56.dp), enabled, RoundedCornerShape(28.dp)) { Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }

@Composable fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) = IconButton(onClick, modifier.size(48.dp)) { Icon(DiaryIcons.Back, stringResource(R.string.ui_back)) }

/** Rows of tiles of which one is chosen. With large letters there are fewer in a row, so that their names fit. */
@Composable fun <T> Tiles(items: List<T>, perRow: Int, modifier: Modifier = Modifier, gap: Dp = 10.dp, tile: @Composable (T, Modifier) -> Unit) {
    val n = if (LocalDensity.current.fontScale > 1.3f) (perRow + 1) / 2 else perRow
    Column(modifier.selectableGroup(), Arrangement.spacedBy(gap)) {
        for (row in items.chunked(n)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(gap)) { for (i in row) tile(i, Modifier.weight(1f)); repeat(n - row.size) { Box(Modifier.weight(1f)) } }
    }
}
