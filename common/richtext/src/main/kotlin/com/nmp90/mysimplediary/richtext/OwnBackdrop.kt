package com.nmp90.mysimplediary.richtext

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.pow
import kotlin.math.roundToInt

/** Where the photos of the diary are. The app says it once, around everything, because richtext does not know the photos. */
val LocalPhotoPath = staticCompositionLocalOf<(String) -> String?> { { null } }

/**
 * Makes a photo readable. It picks dark or light ink, a paper in the colors of the photo, and how thick a veil of that paper has to lie
 * over the part with words, so that even the worst places keep the contrast that tired eyes need.
 */
object Readable {
    private const val ENOUGH = 4.5
    /** A page as on a phone, small: its details do not matter, its light does. */
    private const val W = 39; private const val H = 84

    /** Null when there is no picture at [path]. Not for the main thread. */
    fun measure(photo: String, path: String): Backdrop.Own? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(path, o); if (o.outWidth <= 0) return null
        val b = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = (minOf(o.outWidth, o.outHeight) / 200).coerceAtLeast(1) }) ?: return null
        val w = minOf(b.width, b.height * W / H).coerceAtLeast(1); val h = minOf(b.height, b.width * H / W).coerceAtLeast(1); val left = (b.width - w) / 2; val top = (b.height - h) / 2
        val page = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); android.graphics.Canvas(page).drawBitmap(b, Rect(left, top, left + w, top + h), Rect(0, 0, W, H), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        val calm = (H * CALM).toInt(); return measure(photo, IntArray(W * calm).also { page.getPixels(it, 0, W, 0, 0, W, calm) })
    }

    internal fun measure(photo: String, pixels: IntArray): Backdrop.Own = listOf(false, true).map { dark -> own(photo, pixels, dark) }.minBy { it.veil }

    private fun own(photo: String, pixels: IntArray, dark: Boolean): Backdrop.Own {
        fun mean(shift: Int) = pixels.sumOf { (it shr shift and 255).toDouble() } / pixels.size / 255
        val end = if (dark) 0.0 else 1.0; val (r, g, b) = listOf(16, 8, 0).map(::mean); val ink = (if (dark) Color(0xFFE3E4EC) else Color(0xFF3F4542)).toArgb()
        fun paper(of: Double) = Color((r + (end - r) * of).toFloat(), (g + (end - g) * of).toFloat(), (b + (end - b) * of).toFloat())
        val paper = generateSequence(.6) { it + .05 }.map { paper(it.coerceAtMost(1.0)) }.first { contrast(it.toArgb(), ink) >= 7 || it == paper(1.0) }
        // One place in fifty may be worse: a spark on water, a leaf against the sky.
        fun worst(veil: Float): Double { val p = paper.toArgb(); return pixels.map { contrast(mix(it, p, veil), ink) }.sorted()[pixels.size / 50] }
        return Backdrop.Own(photo, paper, dark, (0..18).map { it * .05f }.firstOrNull { worst(it) >= ENOUGH } ?: .9f)
    }

    private fun mix(a: Int, b: Int, share: Float): Int = listOf(16, 8, 0).fold(0) { all, s -> all or (((a shr s and 255) * (1 - share) + (b shr s and 255) * share).roundToInt() shl s) }
    private fun light(c: Int): Double = listOf(16 to .2126, 8 to .7152, 0 to .0722).sumOf { (s, k) -> val v = (c shr s and 255) / 255.0; k * if (v <= .03928) v / 12.92 else ((v + .055) / 1.055).pow(2.4) }
    internal fun contrast(a: Int, b: Int): Double { val (x, y) = listOf(light(a), light(b)).sortedDescending(); return (x + .05) / (y + .05) }
}
