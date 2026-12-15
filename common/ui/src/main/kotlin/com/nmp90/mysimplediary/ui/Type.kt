package com.nmp90.mysimplediary.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Menus and buttons in English. It has no Cyrillic. */
val Figtree = FontFamily(Font(R.font.figtree_400, FontWeight.Normal), Font(R.font.figtree_500, FontWeight.Medium), Font(R.font.figtree_600, FontWeight.SemiBold), Font(R.font.figtree_700, FontWeight.Bold))

/** Entries in every language, and the whole app in Bulgarian. Separate files, because Android 7 cannot vary one file. */
val Nunito = FontFamily(Font(R.font.nunito_400, FontWeight.Normal), Font(R.font.nunito_600, FontWeight.SemiBold), Font(R.font.nunito_700, FontWeight.Bold))

private fun typeOf(family: FontFamily): Typography {
    fun style(size: Int, line: Int, weight: FontWeight) = TextStyle(fontFamily = family, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)
    val b = FontWeight.Bold; val s = FontWeight.SemiBold; val n = FontWeight.Normal
    return Typography(
        displayLarge = style(40, 48, b), displayMedium = style(36, 44, b), displaySmall = style(32, 40, b), headlineLarge = style(30, 36, b), headlineMedium = style(26, 32, s), headlineSmall = style(22, 28, b),
        titleLarge = style(20, 26, s), titleMedium = style(18, 24, s), titleSmall = style(16, 22, s), bodyLarge = style(16, 23, n), bodyMedium = style(14, 20, n), bodySmall = style(13, 18, n), labelLarge = style(16, 22, s), labelMedium = style(14, 20, s), labelSmall = style(12, 16, s))
}

internal val FigtreeType = typeOf(Figtree)
internal val NunitoType = typeOf(Nunito)
