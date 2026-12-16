package com.nmp90.mysimplediary.art

import android.util.Xml
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import org.xmlpull.v1.XmlPullParser

internal class Drawing(val left: Float, val top: Float, val width: Float, val height: Float, private val parts: List<Part>) {
    fun draw(on: DrawScope) = parts.forEach { it.draw(on) }
    fun part(left: Float, top: Float, width: Float, height: Float) = Drawing(left, top, width, height, parts)
}

internal sealed interface Part { fun draw(on: DrawScope) }

internal class Group(private val matrix: Matrix?, private val clip: Path?, private val parts: List<Part>) : Part {
    override fun draw(on: DrawScope) = on.withTransform({ if (matrix != null) transform(matrix) }) { if (clip == null) parts.forEach { it.draw(this) } else clipPath(clip) { parts.forEach { it.draw(this) } } }
}

internal class Shape(private val path: Path, private val fill: Brush?, private val line: Brush?, private val stroke: Stroke?, private val alpha: Float, private val lineAlpha: Float) : Part {
    override fun draw(on: DrawScope) { if (fill != null) on.drawPath(path, fill, alpha); if (line != null && stroke != null) on.drawPath(path, line, alpha * lineAlpha, stroke) }
}

/** Reads the small part of SVG that our own drawings use. Anything else is an error, so that a drawing is never half shown. */
internal class DrawingReader(private val colors: Map<String, String>) {
    private class Fade(val radial: Boolean, val x1: Float, val y1: Float, val x2: Float, val y2: Float) { val stops = ArrayList<Pair<Float, Color>>() }
    private val fades = HashMap<String, Fade>(); private val clips = HashMap<String, Path>()

    fun read(svg: String): Drawing {
        val x = Xml.newPullParser().apply { setInput(svg.reader()); nextTag() }
        val box = x.text("viewBox")!!.split(' ').map(String::toFloat)
        return Drawing(box[0], box[1], box[2], box[3], children(x))
    }

    private fun children(x: XmlPullParser): List<Part> = buildList {
        while (x.next() != XmlPullParser.END_TAG) if (x.eventType == XmlPullParser.START_TAG) when (x.name) {
            "defs" -> addAll(children(x))
            "linearGradient", "radialGradient" -> fade(x)
            "clipPath" -> { val id = x.text("id")!!; x.nextTag(); clips[id] = outline(x); skip(x); x.nextTag() }
            "g" -> { val m = matrix(x.text("transform")); val clip = x.text("clip-path")?.let { clips.getValue(it.id()) }; add(Group(m, clip, children(x))) }
            else -> { add(shape(x)); skip(x) }
        }
    }

    private fun skip(x: XmlPullParser) { check(x.nextTag() == XmlPullParser.END_TAG) { "unexpected ${x.name}" } }

    private fun fade(x: XmlPullParser) {
        val f = Fade(x.name == "radialGradient", x.number("x1") ?: 0f, x.number("y1") ?: 0f, x.number("x2") ?: 1f, x.number("y2") ?: 0f); fades[x.text("id")!!] = f
        while (x.nextTag() == XmlPullParser.START_TAG) { f.stops += x.number("offset")!! to color(x.text("stop-color")!!).copy(alpha = x.number("stop-opacity") ?: 1f); skip(x) }
    }

    private fun shape(x: XmlPullParser): Part {
        val path = outline(x); val box = path.getBounds(); val fill = x.text("fill").let { if (it == null) SolidColor(Color.Black) else brush(it, box) }
        val line = x.text("stroke")?.let { brush(it, box) }
        val stroke = line?.let { Stroke(x.number("stroke-width") ?: 1f, cap = if (x.text("stroke-linecap") == "round") StrokeCap.Round else StrokeCap.Butt, join = if (x.text("stroke-linejoin") == "round") StrokeJoin.Round else StrokeJoin.Miter) }
        val part = Shape(path, fill, line, stroke, x.number("opacity") ?: 1f, x.number("stroke-opacity") ?: 1f)
        return matrix(x.text("transform"))?.let { Group(it, null, listOf(part)) } ?: part
    }

    private fun outline(x: XmlPullParser): Path {
        fun n(name: String) = x.number(name) ?: 0f
        return when (x.name) {
            "path" -> PathParser().parsePathString(x.text("d")!!).toPath()
            "rect" -> Path().apply { val r = n("rx"); addRoundRect(RoundRect(Rect(Offset(n("x"), n("y")), androidx.compose.ui.geometry.Size(n("width"), n("height"))), CornerRadius(r, r))) }
            "circle" -> Path().apply { addOval(Rect(Offset(n("cx"), n("cy")), n("r"))) }
            "ellipse" -> Path().apply { addOval(Rect(n("cx") - n("rx"), n("cy") - n("ry"), n("cx") + n("rx"), n("cy") + n("ry"))) }
            else -> error("a drawing uses <${x.name}>")
        }
    }

    private fun brush(value: String, box: Rect): Brush? {
        if (value == "none") return null
        if (!value.startsWith("url")) return SolidColor(color(value))
        val f = fades.getValue(value.id()); val stops = f.stops.toTypedArray()
        return if (f.radial) Brush.radialGradient(*stops, center = box.center, radius = maxOf(box.width, box.height) / 2)
        else Brush.linearGradient(*stops, start = Offset(box.left + f.x1 * box.width, box.top + f.y1 * box.height), end = Offset(box.left + f.x2 * box.width, box.top + f.y2 * box.height))
    }

    private fun color(hex: String): Color { val c = (colors[hex.uppercase()] ?: hex).removePrefix("#"); check(c.length == 6) { "color $hex" }; return Color(c.toLong(16).toInt() or (0xFF shl 24)) }

    private fun matrix(text: String?): Matrix? {
        if (text == null) return null
        val m = Matrix()
        for (part in OPERATION.findAll(text)) {
            val n = part.groupValues[2].trim().split(' ', ',').filter(String::isNotEmpty).map(String::toFloat)
            when (part.groupValues[1]) {
                "translate" -> m.translate(n[0], n.getOrElse(1) { 0f })
                "scale" -> m.scale(n[0], n.getOrElse(1) { n[0] })
                "rotate" -> if (n.size == 3) { m.translate(n[1], n[2]); m.rotateZ(n[0]); m.translate(-n[1], -n[2]) } else m.rotateZ(n[0])
                else -> error("a drawing uses ${part.groupValues[1]}")
            }
        }
        return m
    }

    private fun XmlPullParser.text(name: String): String? = getAttributeValue(null, name)
    private fun XmlPullParser.number(name: String): Float? = text(name)?.toFloat()
    private fun String.id() = substringAfter('#').substringBefore(')')
    private companion object { val OPERATION = Regex("(\\w+)\\(([^)]*)\\)") }
}
