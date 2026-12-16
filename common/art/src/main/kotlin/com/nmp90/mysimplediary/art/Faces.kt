package com.nmp90.mysimplediary.art

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The five faces of something, each with its word. Without [onPick] they are only shown. With large letters they stand in two rows. */
@Composable fun FaceRow(character: Character, tint: Int, chosen: Level?, modifier: Modifier = Modifier, onPick: ((Level) -> Unit)? = null) {
    val rows = if (LocalDensity.current.fontScale > 1.3f) Level.entries.chunked(3) else listOf(Level.entries)
    Column(modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) { for (row in rows) Row(Modifier.fillMaxWidth()) {
        for (l in row) {
            val on = l == chosen; val ring = if (on) Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier
            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).then(if (onPick != null) Modifier.selectable(on, role = Role.RadioButton) { onPick(l) } else Modifier).heightIn(min = 48.dp).padding(vertical = 4.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 2.dp).aspectRatio(1f).then(ring), Alignment.Center) { Face(character, l, Modifier.padding(8.dp), tint, 52.dp) }
                Text(stringResource(l.title), color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
        }
        if (row.size < 3) Box(Modifier.weight(1f))
    } }
}

@Composable fun tintColor(character: Character, tint: Int): Color { val shelf = ArtShelf.of(LocalContext.current); return remember(shelf, character, tint) { shelf.tint(character, tint) } }
