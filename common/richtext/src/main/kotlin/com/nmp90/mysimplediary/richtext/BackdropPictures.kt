package com.nmp90.mysimplediary.richtext

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The pictures in memory: a few large ones and all the small ones. */
object BackdropPictures {
    private val large = LruCache<String, ImageBitmap>(2); private val small = LruCache<String, ImageBitmap>(Backdrop.pictures.size)
    internal fun ready(picture: Backdrop.Picture, tiny: Boolean): ImageBitmap? = (if (tiny) small else large).get(picture.file)

    /** Reads it from the app's files. Not for the main thread. */
    fun load(context: Context, picture: Backdrop.Picture, tiny: Boolean): ImageBitmap = ready(picture, tiny) ?: context.assets.open("backgrounds/${picture.file}.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = if (tiny) 4 else 1 })!!.asImageBitmap() }.also { (if (tiny) small else large).put(picture.file, it) }
}

/** A backdrop alone, cut to fit. [tiny] is enough for tiles and for the strips in lists. Its own color is there until the picture is. */
@Composable fun BackdropImage(backdrop: Backdrop, modifier: Modifier = Modifier, tiny: Boolean = false, focus: Float = (backdrop as? Backdrop.Picture)?.focus ?: 1f) {
    Box(modifier.background(backdrop.paper)) {
        if (backdrop is Backdrop.Picture) {
            val context = LocalContext.current.applicationContext
            val image by produceState(BackdropPictures.ready(backdrop, tiny), backdrop, tiny) { value = BackdropPictures.ready(backdrop, tiny) ?: withContext(Dispatchers.IO) { BackdropPictures.load(context, backdrop, tiny) } }
            image?.let { Image(it, null, Modifier.matchParentSize(), alignment = BiasAlignment(0f, focus * 2 - 1), contentScale = ContentScale.Crop) }
        }
        if (backdrop is Backdrop.Own) OwnPhoto(backdrop, Modifier.matchParentSize(), tiny)
    }
}

@Composable private fun OwnPhoto(backdrop: Backdrop.Own, modifier: Modifier, tiny: Boolean) {
    val path = LocalPhotoPath.current(backdrop.photo) ?: return; val width = LocalResources.current.displayMetrics.widthPixels.let { if (tiny) it / 3 else it }
    val photo by produceState(PhotoPictures.ready(path, width), path, width) { value = PhotoPictures.ready(path, width) ?: withContext(Dispatchers.IO) { PhotoPictures.load(path, width) } }
    photo?.let { Image(it.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop) }
    // Nothing is written on the small copies.
    if (photo != null && !tiny) Box(modifier.background(Brush.verticalGradient(0f to backdrop.paper.copy(alpha = backdrop.veil), CALM to backdrop.paper.copy(alpha = backdrop.veil), CALM + .25f to backdrop.paper.copy(alpha = backdrop.veil / 4), 1f to backdrop.paper.copy(alpha = backdrop.veil / 4))))
}

/** A whole page with the backdrop standing still behind it, and its ink for everything written there. */
@Composable fun BackdropPage(backdrop: Backdrop, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier) { BackdropImage(backdrop, Modifier.matchParentSize(), focus = 1f); CompositionLocalProvider(LocalContentColor provides backdrop.ink) { content() } }
}

/**
 * Words on a backdrop. The upper part of each picture is calm sky; once the words come down to what is drawn below it, a sheet of paper appears under them.
 * [calm] is how much height the words have before that.
 */
@Composable fun OnBackdrop(backdrop: Backdrop, calm: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var height by remember { mutableIntStateOf(0) }
    Box(modifier.onSizeChanged { height = it.height }.paperUnder(backdrop, height > calm)) { CompositionLocalProvider(LocalContentColor provides backdrop.ink, content = content) }
}

/** The sheet of paper itself. A color needs none. */
@Composable fun Modifier.paperUnder(backdrop: Backdrop?, shown: Boolean): Modifier {
    val edge = with(LocalDensity.current) { 12.dp.toPx() }
    return if (shown && backdrop != null && backdrop !is Backdrop.Plain) drawBehind { drawRoundRect(backdrop.paper.copy(alpha = SHEET), Offset(-edge, -edge), Size(size.width + 2 * edge, size.height + 2 * edge), CornerRadius(2 * edge)) } else this
}

/** The share of a page that is calm enough to write on. Checked for every picture by a test. */
const val CALM = .42f
internal const val SHEET = .86f
