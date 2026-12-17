package com.nmp90.mysimplediary.ui

import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class Palette { Sage, Rose }

/** How the whole app looks right now. [wallpaper] wins over [palette] where the phone can do it. */
@Immutable data class DiaryLook(val palette: Palette = Palette.Sage, val dark: Boolean = false, val wallpaper: Boolean = false)

/** Colors that Material has no role for. The moods are the same in every look, so that a color always means one thing. */
@Immutable data class DiaryColors(val room: Color, val soft: Color, val hairline: Color, val plus: Color, val moods: List<Color> = Moods)

val Moods = listOf(Color(0xFFC0694E), Color(0xFFE3A47F), Color(0xFFE4D9C2), Color(0xFF95C3A8), Color(0xFF3F7D60))
/** Sticky notes on a wall. Paper has its color by day and by night, so the ink on it is always [OnMood].first. */
val StickyNotes = listOf(Color(0xFFFFE8A3), Color(0xFFFAD2C1), Color(0xFFD5EADC), Color(0xFFE4DAF3))
/** Dark and light ink for what stands on a mood. */
val OnMood = Color(0xFF1B1D1B) to Color(0xFFFFFFFE)
val LocalDiaryLook = staticCompositionLocalOf { DiaryLook() }
val LocalDiaryColors = staticCompositionLocalOf { colorsOf(DiaryLook()) }

object Diary { val colors: DiaryColors @Composable get() = LocalDiaryColors.current; val look: DiaryLook @Composable get() = LocalDiaryLook.current }

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun canMatchWallpaper() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable fun DiaryTheme(look: DiaryLook, content: @Composable () -> Unit) {
    val scheme = if (look.wallpaper && canMatchWallpaper()) LocalContext.current.let { if (look.dark) dynamicDarkColorScheme(it) else dynamicLightColorScheme(it) } else schemeOf(look).run { copy(inverseSurface = onSurface, inverseOnSurface = surface, inversePrimary = primaryContainer) }
    val cyrillic = LocalConfiguration.current.locales[0].language in setOf("bg", "ru", "uk", "sr", "mk", "be")
    CompositionLocalProvider(LocalDiaryLook provides look, LocalDiaryColors provides if (look.wallpaper && canMatchWallpaper()) colorsOf(look).copy(room = scheme.surfaceContainerLow, soft = scheme.secondaryContainer, hairline = scheme.surfaceContainerHigh) else colorsOf(look)) {
        MaterialTheme(colorScheme = scheme, typography = if (cyrillic) NunitoType else FigtreeType) { CompositionLocalProvider(LocalContentColor provides scheme.onSurface, content = content) }
    }
}

/** While a page has a color of its own under the clock and the battery, their signs follow it and not the theme. */
@Composable fun StatusBarOver(dark: Boolean) {
    val view = LocalView.current; val theme = Diary.look.dark
    DisposableEffect(view, dark, theme) {
        val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()?.window
        fun light(on: Boolean) { if (window != null) WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = on }
        light(!dark); onDispose { light(!theme) }
    }
}

/** The colors of a look where there is no DiaryTheme, as in the widget. */
fun colorsFor(look: DiaryLook): ColorScheme = schemeOf(look)

internal fun colorsOf(look: DiaryLook) = when {
    look.palette == Palette.Sage && !look.dark -> DiaryColors(Color(0xFFE3EEE5), Color(0xFFE4F4EA), Color(0xFFE7ECE5), Color(0xFF6E5E8C))
    look.palette == Palette.Rose && !look.dark -> DiaryColors(Color(0xFFF8E4E8), Color(0xFFFDEDF1), Color(0xFFF1E6E9), Color(0xFF6E5E8C))
    look.palette == Palette.Sage -> DiaryColors(Color(0xFF1A1E1B), Color(0xFF2B3A33), Color(0xFF39413B), Color(0xFFC9B8E8))
    else -> DiaryColors(Color(0xFF1E181A), Color(0xFF3E2A31), Color(0xFF433539), Color(0xFFC9B8E8))
}

internal fun schemeOf(look: DiaryLook): ColorScheme = when {
    look.palette == Palette.Sage && !look.dark -> lightColorScheme(
        primary = Color(0xFF3F6A57), onPrimary = Color.White, primaryContainer = Color(0xFFCBE9D8), onPrimaryContainer = Color(0xFF0F2A1F), secondary = Color(0xFF50627A), onSecondary = Color.White, secondaryContainer = Color(0xFFDCE5F2), onSecondaryContainer = Color(0xFF1B2836),
        tertiary = Color(0xFF6E5E8C), onTertiary = Color.White, tertiaryContainer = Color(0xFFEDE3F6), onTertiaryContainer = Color(0xFF2E2340), surface = Color(0xFFF5F7F3), background = Color(0xFFF5F7F3), surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFEEF2EC), surfaceContainer = Color(0xFFE7ECE5), surfaceContainerHigh = Color(0xFFE1E7DF), surfaceContainerHighest = Color(0xFFDBE2D9), surfaceVariant = Color(0xFFE7ECE5),
        onSurface = Color(0xFF1B1D1B), onBackground = Color(0xFF1B1D1B), onSurfaceVariant = Color(0xFF4A524C), outline = Color(0xFF727971), outlineVariant = Color(0xFFC4CBC3), error = Color(0xFFA8452F), onError = Color.White)
    look.palette == Palette.Rose && !look.dark -> lightColorScheme(
        primary = Color(0xFF8F4A62), onPrimary = Color.White, primaryContainer = Color(0xFFFAD9E2), onPrimaryContainer = Color(0xFF3B0C1E), secondary = Color(0xFF7D5540), onSecondary = Color.White, secondaryContainer = Color(0xFFF8E3D5), onSecondaryContainer = Color(0xFF3D2417),
        tertiary = Color(0xFF6E5E8C), onTertiary = Color.White, tertiaryContainer = Color(0xFFEDE3F6), onTertiaryContainer = Color(0xFF2E2340), surface = Color(0xFFFBF7F7), background = Color(0xFFFBF7F7), surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF6EEEF), surfaceContainer = Color(0xFFF1E6E9), surfaceContainerHigh = Color(0xFFEBDFE2), surfaceContainerHighest = Color(0xFFE6D8DC), surfaceVariant = Color(0xFFF1E6E9),
        onSurface = Color(0xFF211A1C), onBackground = Color(0xFF211A1C), onSurfaceVariant = Color(0xFF574A4E), outline = Color(0xFF84757A), outlineVariant = Color(0xFFD8C9CD), error = Color(0xFFA8452F), onError = Color.White)
    look.palette == Palette.Sage -> darkColorScheme(
        primary = Color(0xFFA6D0BB), onPrimary = Color(0xFF0F2A1F), primaryContainer = Color(0xFF2A4F3F), onPrimaryContainer = Color(0xFFCBE9D8), secondary = Color(0xFFB9C8DE), onSecondary = Color(0xFF1B2836), secondaryContainer = Color(0xFF2F3A49), onSecondaryContainer = Color(0xFFD6E2F3),
        tertiary = Color(0xFFC9B8E8), onTertiary = Color(0xFF2E2340), tertiaryContainer = Color(0xFF4B3F60), onTertiaryContainer = Color(0xFFEADFFB), surface = Color(0xFF111412), background = Color(0xFF111412), surfaceContainerLowest = Color(0xFF202622), surfaceContainerLow = Color(0xFF1A1E1B), surfaceContainer = Color(0xFF1E2320), surfaceContainerHigh = Color(0xFF282E2A), surfaceContainerHighest = Color(0xFF333A35), surfaceVariant = Color(0xFF39413B),
        onSurface = Color(0xFFE1E4DF), onBackground = Color(0xFFE1E4DF), onSurfaceVariant = Color(0xFFC0C9C1), outline = Color(0xFF8D958E), outlineVariant = Color(0xFF414942), error = Color(0xFFF0A38F), onError = Color(0xFF4A1509))
    else -> darkColorScheme(
        primary = Color(0xFFF0B3C5), onPrimary = Color(0xFF3B0C1E), primaryContainer = Color(0xFF6B3347), onPrimaryContainer = Color(0xFFFAD9E2), secondary = Color(0xFFE5BFA9), onSecondary = Color(0xFF3D2417), secondaryContainer = Color(0xFF523A2A), onSecondaryContainer = Color(0xFFF8E3D5),
        tertiary = Color(0xFFC9B8E8), onTertiary = Color(0xFF2E2340), tertiaryContainer = Color(0xFF4B3F60), onTertiaryContainer = Color(0xFFEADFFB), surface = Color(0xFF161113), background = Color(0xFF161113), surfaceContainerLowest = Color(0xFF271F22), surfaceContainerLow = Color(0xFF1E181A), surfaceContainer = Color(0xFF231C1F), surfaceContainerHigh = Color(0xFF2E2629), surfaceContainerHighest = Color(0xFF393034), surfaceVariant = Color(0xFF433539),
        onSurface = Color(0xFFEDE0E3), onBackground = Color(0xFFEDE0E3), onSurfaceVariant = Color(0xFFD0C3C7), outline = Color(0xFF998C90), outlineVariant = Color(0xFF514348), error = Color(0xFFF0A38F), onError = Color(0xFF4A1509))
}
