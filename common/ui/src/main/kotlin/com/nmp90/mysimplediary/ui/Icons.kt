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
    val Earlier by icon("M15 6l-6 6 6 6", mirror = true)
    val Send by icon("M5 12h14M13 6l6 6-6 6", mirror = true)
    val Tag by icon("M4 4h8l8 8-8 8-8-8zM8 8h.01")
    val Plus by icon("M5 12h14M12 5v14")
    val Microphone by icon("M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5 11a7 7 0 0 0 14 0M12 18v3")
    val Check by icon("M5 12.5l4.500 4.500L19 7.500")
    val Pen by icon("M5 19l1-4L16 5l3 3L9 18z")
    val Search by icon("M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14M16.500 16.500L21 21")
    val Recent by icon("M4 12a8 8 0 1 0 2.500-5.800M4 4v4h4M12 8v4l3 2")
    val Journal by icon("M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3zM5 17a3 3 0 0 1 3-3h11")
    val Calendar by icon("M6 5h12a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3zM3 10h18M8 3v4M16 3v4")
    val Insights by icon("M4 20h16M4 16l5-5 4 3 7-7")
    val Settings by icon("M4 7h9M17 7h3M4 17h3M11 17h9M15 5v4M9 15v4")
    val Palette by icon("M12 3a9 9 0 0 0 0 18c1.500 0 2-1 1.500-2.200-.6-1.400.4-2.800 1.900-2.800H18a3 3 0 0 0 3-3c0-5.500-4-10-9-10zM7.500 11h.01M10 7h.01M15 7h.01")
    val Close by icon("M6 6l12 12M18 6L6 18")
    val Lock by icon("M6 11h12v9H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3")
    val Letter by icon("M5 19L12 5l7 14M7.5 14h9")
    val Down by icon("M7 10l5 5 5-5")
    val More by icon("M12 5.5h.01M12 12h.01M12 18.500h.01", width = 3.8f)
    val Bullets by icon("M9 6h11M9 12h11M9 18h11M4.500 6h.01M4.500 12h.01M4.500 18h.01")
    val Checks by icon("M4 6l1.500 1.500L8 5M4 13l1.500 1.500L8 12M11 6h9M11 13h9M11 19h9")
    val Numbers by icon("M10 6h10M10 12h10M10 18h10M4 5l1.500-1v5M4 14.500q1.500-1.500 2.500 0T4 18.500h2.700")
    val Heading by icon("M6 5v14M16 5v14M6 12h10")
    val Bold by icon("M7 5h6a3.500 3.500 0 0 1 0 7H7zM7 12h7a3.500 3.500 0 0 1 0 7H7z")
    val Italic by icon("M10 5h8M6 19h8M14 5l-4 14")
    val Quote by icon("M5 6v12M10 8h10M10 12h10M10 16h7")
    val Picture by icon("M4 5h16v14H4zM4 16l4.500-4.500 4 4 3-3 4.500 4.500M15.500 9h.01")
    val Camera by icon("M4 8h3l2-3h6l2 3h3v11H4zM12 17a3.500 3.500 0 1 0 0-7 3.500 3.500 0 0 0 0 7z")
    val Pin by icon("M9 4h6l-1 6 3 3v2H7v-2l3-3zM12 15v6")
    val Share by icon("M12 15V4M8 8l4-4 4 4M5 14v5h14v-5")
    val Delete by icon("M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13M10 11v5M14 11v5")
    val Another by icon("M4 7h11l-3-3M20 17H9l3 3")
    val Question by icon("M4 5h16v11h-8l-4 4v-4H4zM10 9a2 2 0 1 1 2.500 2v.500M12.500 13.500h.01")
    val Smile by icon("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18M8.500 14.500q3.500 3.500 7 0M9 10h.01M15 10h.01")
    val Handle by icon("M8 6h.01M8 12h.01M8 18h.01M16 6h.01M16 12h.01M16 18h.01", width = 3f)
    val Bell by icon("M6 17V11a6 6 0 0 1 12 0v6l1.500 1.500h-15zM10 21h4M12 3v2")
    val Hidden by icon("M4 4l16 16M9.500 5.600A9 9 0 0 1 12 5.250c5 0 8 4 9 6.750a12 12 0 0 1-2.600 3.800M6.300 7.500A12 12 0 0 0 3 12c1 2.750 4 6.750 9 6.750a9 9 0 0 0 4-.9M10 10a3 3 0 0 0 4 4")
    val Minus by icon("M5 12h14")
    val Finger by icon("M7 18.500c1-1.800 1.300-3.600 1.300-6a3.700 3.700 0 0 1 7.400 0c0 1.500-.1 3-.4 4.500M12 12.500c0 3.200-.6 5.700-1.800 8M5.200 14.500c.2-.7.3-1.400.3-2.200a6.500 6.500 0 0 1 11-4.600M18.300 10.500c.3 2.600.2 5-.4 7.500M14.300 20.500c.2-.6.4-1.200.5-1.800M8 4.700a9 9 0 0 1 8.500.3")
    val Card by icon("M3 6h18v12H3zM3 10h18M7 14.500h4")
    val Icons by icon("M4 4h6.500v6.500H4zM13.500 4H20v6.500h-6.500zM4 13.500h6.500V20H4zM13.500 13.500H20V20h-6.500z")
    val Cloud by icon("M7 18a4 4 0 0 1-.5-7.950A5.500 5.500 0 0 1 17 9.500a4.250 4.250 0 0 1 .5 8.500z")
    val Home by icon("M4 11l8-7 8 7M6 10v10h12V10M10 20v-6h4v6")

    private fun icon(path: String, mirror: Boolean = false, width: Float = 1.8f) = lazy {
        ImageVector.Builder("diary", 24.dp, 24.dp, 24f, 24f, autoMirror = mirror)
            .addPath(addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = width, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()
    }
}
