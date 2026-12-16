package com.nmp90.mysimplediary.richtext

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** The colors an entry is written with, the same while it is written and while it is read. */
@Immutable data class Inks(val text: Color, val quiet: Color, val accent: Color, val onAccent: Color) {
    companion object {
        /** On a backdrop everything is in its own ink, because the colors of the theme may not be readable there. */
        @Composable fun on(backdrop: Backdrop?): Inks = if (backdrop != null) Inks(backdrop.ink, backdrop.quietInk, backdrop.ink, backdrop.paper)
            else MaterialTheme.colorScheme.run { Inks(onSurface, onSurfaceVariant, primary, surfaceContainerLowest) }
    }
}

/** The signs before the lines of a list. Drawn here for both the editor and the reading, so that they cannot differ. [em] is the size of the text. */
object ListSigns {
    /** How far the words of a list stand from the edge. */
    fun indent(em: Float) = em * 1.85f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun bullet(canvas: Canvas, left: Float, baseline: Float, em: Float, inks: Inks) { paint.style = Paint.Style.FILL; paint.color = inks.text.toArgb(); canvas.drawCircle(left + em * .6f, baseline - em * .33f, em * .16f, paint) }

    fun box(canvas: Canvas, left: Float, baseline: Float, em: Float, done: Boolean, inks: Inks) {
        val side = em * 1.12f; val top = baseline - em * .35f - side / 2; val r = em * .28f; val line = em * .11f; val l = left + line / 2
        paint.color = (if (done) inks.accent else inks.quiet).toArgb(); paint.strokeWidth = line; paint.strokeCap = Paint.Cap.ROUND; paint.strokeJoin = Paint.Join.ROUND
        paint.style = if (done) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE; canvas.drawRoundRect(l, top, l + side, top + side, r, r, paint)
        if (done) { paint.style = Paint.Style.STROKE; paint.color = inks.onAccent.toArgb(); canvas.drawPath(Path().apply { moveTo(l + side * .26f, top + side * .53f); lineTo(l + side * .44f, top + side * .7f); lineTo(l + side * .75f, top + side * .34f) }, paint) }
    }
}
