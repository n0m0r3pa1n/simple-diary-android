package com.nmp90.mysimplediary.art

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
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

/** A face as a picture, for where nothing can be drawn: the widget and notifications. [size] is in pixels. */
fun faceBitmap(context: Context, character: Character, level: Level, tint: Int, size: Int): Bitmap = faceImage(context, character, level, tint, size).asAndroidBitmap()

/** The house by day as a picture, for the cover of a book. Seen from near, cut to [width] by [height]. */
fun houseBitmap(context: Context, place: Place, width: Int, height: Int): Bitmap {
    val image = ImageBitmap(width, height); val drawing = ArtShelf.of(context).place(place, night = false, rose = false).let { d -> HouseView.Near.part!!.let { d.part(it.left, it.top, it.width, it.height) } }; val scale = maxOf(width / drawing.width, height / drawing.height)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) { withTransform({ translate((width - drawing.width * scale) / 2, height - drawing.height * scale); scale(scale, scale, Offset.Zero); translate(-drawing.left, -drawing.top) }) { drawing.draw(this) } }
    return image.asAndroidBitmap()
}

/** All faces of a busy screen fit in two megabytes. */
private val kept = object : LruCache<String, ImageBitmap>(2_048) { override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4 / 1024 + 1 }

internal fun faceImage(context: Context, character: Character, level: Level, tint: Int, size: Int): ImageBitmap {
    val name = "${character.id} ${level.number} $tint $size"; kept.get(name)?.let { return it }
    val image = ImageBitmap(size, size); val drawing = ArtShelf.of(context).face(character, level, tint)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(size.toFloat(), size.toFloat())) { withTransform({ scale(size / drawing.width, size / drawing.width, Offset.Zero); translate(-drawing.left, -drawing.top) }) { drawing.draw(this) } }
    return image.also { kept.put(name, it) }
}
