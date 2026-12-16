package com.nmp90.mysimplediary.richtext

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Photos in memory, only as large as the screen needs them. A tenth of what the app may use. */
object PhotoPictures {
    private val kept = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 10_240).toInt()) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024 + 1 }
    private fun key(path: String, width: Int) = "$path ${width / 400}"
    fun ready(path: String, width: Int): Bitmap? = kept.get(key(path, width))

    /** Null when the file is not there or is not a picture. Not for the main thread. */
    fun load(path: String, width: Int): Bitmap? = ready(path, width) ?: runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(path, o)
        var s = 1; while (o.outWidth / (s * 2) >= width.coerceAtLeast(1)) s *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })
    }.getOrNull()?.also { kept.put(key(path, width), it) }
    fun exists(path: String?) = path != null && File(path).exists()
}

/** How a photo stands in an entry, while it is written and while it is read. In dp. */
object PhotoFrame { const val HEIGHT = 178; const val CORNER = 20; const val GAP = 6 }

/** A photo with its words under it. Without a [path] it says that this phone does not have the photo. */
@Composable fun EntryPhoto(path: String?, words: String, inks: Inks, modifier: Modifier = Modifier, height: Int = PhotoFrame.HEIGHT) {
    val width = LocalResources.current.displayMetrics.widthPixels; val said = words.ifBlank { stringResource(R.string.richtext_photo) }
    val picture by produceState(path?.let { PhotoPictures.ready(it, width) }, path) { if (path != null && value == null) value = withContext(Dispatchers.IO) { PhotoPictures.load(path, width) } }
    Column(modifier.fillMaxWidth().padding(vertical = PhotoFrame.GAP.dp), Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(PhotoFrame.CORNER.dp)).background(inks.quiet.copy(alpha = .16f)).semantics { contentDescription = said; role = Role.Image }, Alignment.Center) {
            picture?.let { Image(it.asImageBitmap(), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop) } ?: run { if (path == null) Text(stringResource(R.string.richtext_no_photo), Modifier.padding(16.dp), color = inks.quiet, style = MaterialTheme.typography.bodyMedium) }
        }
        if (words.isNotBlank()) Text(words, Modifier.padding(start = 4.dp), color = inks.quiet, style = MaterialTheme.typography.bodySmall)
    }
}
