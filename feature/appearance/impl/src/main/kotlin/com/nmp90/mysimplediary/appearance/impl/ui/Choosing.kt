package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.appearance.impl.R
import com.nmp90.mysimplediary.ui.DiaryIcons

/** Rows of tiles of which one is chosen. With large letters there are fewer in a row, so that their names fit. */
@Composable internal fun <T> Tiles(items: List<T>, perRow: Int, modifier: Modifier = Modifier, gap: Dp = 10.dp, tile: @Composable (T, Modifier) -> Unit) {
    val n = if (LocalDensity.current.fontScale > 1.3f) (perRow + 1) / 2 else perRow
    Column(modifier.selectableGroup(), Arrangement.spacedBy(gap)) {
        for (row in items.chunked(n)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(gap)) { for (i in row) tile(i, Modifier.weight(1f)); repeat(n - row.size) { Box(Modifier.weight(1f)) } }
    }
}

/** A picture to choose, with a lock when it comes with Plus. Locked ones can be tried on too. */
@Composable internal fun Tile(name: String, chosen: Boolean, locked: Boolean, onPick: () -> Unit, modifier: Modifier, radius: Dp, picture: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(radius); val said = if (locked) stringResource(R.string.choose_plus, name) else name
    Box(modifier.semantics(mergeDescendants = true) { contentDescription = said }.then(if (chosen) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(radius + 4.dp)) else Modifier).padding(5.dp).clip(shape).selectable(chosen, role = Role.RadioButton, onClick = onPick)) { picture(); if (locked) Locked(Modifier.align(Alignment.TopEnd).padding(6.dp)) }
}

@Composable internal fun Locked(modifier: Modifier = Modifier) = Box(modifier.size(22.dp).background(MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape), Alignment.Center) { Icon(DiaryIcons.Lock, null, Modifier.size(14.dp), MaterialTheme.colorScheme.tertiary) }

/** Close, the name of the choice, and the button that makes it, or that leads to Plus. */
@Composable internal fun ChoosingBar(title: String, locked: Boolean, onClose: () -> Unit, onApply: () -> Unit, onPlus: () -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClose, Modifier.size(48.dp)) { Icon(DiaryIcons.Close, stringResource(R.string.choose_close)) }
        Text(title, Modifier.weight(1f).padding(start = 6.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Button(if (locked) onPlus else onApply, Modifier.heightIn(min = 48.dp), colors = if (locked) ButtonDefaults.buttonColors(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.onTertiary) else ButtonDefaults.buttonColors()) { Text(stringResource(if (locked) R.string.choose_unlock else R.string.choose_apply), style = MaterialTheme.typography.labelMedium) }
    }

@Composable internal fun tileLine(chosen: Boolean) = BorderStroke(if (chosen) 2.dp else 1.dp, if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
