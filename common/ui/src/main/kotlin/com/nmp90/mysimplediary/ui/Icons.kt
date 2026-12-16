package com.nmp90.mysimplediary.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The icons of the design, drawn with one line. */
object DiaryIcons {
    val Back by icon("M19 12H5M11 6l-6 6 6 6", mirror = true)
    val Next by icon("M9 6l6 6-6 6", mirror = true)
    val Plus by icon("M5 12h14M12 5v14")
    val Microphone by icon("M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5 11a7 7 0 0 0 14 0M12 18v3")
    val Check by icon("M5 12.5l4.500 4.500L19 7.500")
    val Pen by icon("M5 19l1-4L16 5l3 3L9 18z")
    val Search by icon("M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14M16.500 16.500L21 21")
    val Journal by icon("M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3zM5 17a3 3 0 0 1 3-3h11")
    val Calendar by icon("M6 5h12a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3zM3 10h18M8 3v4M16 3v4")
    val Insights by icon("M4 20h16M4 16l5-5 4 3 7-7")
    val Settings by icon("M4 7h9M17 7h3M4 17h3M11 17h9M15 5v4M9 15v4")
    val Palette by icon("M12 3a9 9 0 0 0 0 18c1.500 0 2-1 1.500-2.200-.6-1.400.4-2.800 1.900-2.800H18a3 3 0 0 0 3-3c0-5.500-4-10-9-10zM7.500 11h.01M10 7h.01M15 7h.01")
    val Close by icon("M6 6l12 12M18 6L6 18")
    val Lock by icon("M6 11h12v9H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3")
    val Letter by icon("M5 19L12 5l7 14M7.5 14h9")
    val Home by icon("M4 11l8-7 8 7M6 10v10h12V10M10 20v-6h4v6")

    private fun icon(path: String, mirror: Boolean = false) = lazy {
        ImageVector.Builder("diary", 24.dp, 24.dp, 24f, 24f, autoMirror = mirror)
            .addPath(addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()
    }
}
