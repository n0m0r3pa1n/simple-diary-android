package com.nmp90.mysimplediary.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class ThemeTest {
    private val looks = Palette.entries.flatMap { p -> listOf(DiaryLook(p), DiaryLook(p, dark = true)) }
    private fun contrast(a: Color, b: Color): Float { val (x, y) = listOf(a.luminance(), b.luminance()).sortedDescending(); return (x + .05f) / (y + .05f) }

    @Test fun `words can be read on every color they are put on`() {
        for (look in looks) schemeOf(look).run {
            val c = colorsOf(look)
            val pairs = mapOf("on primary" to (onPrimary to primary), "on primary container" to (onPrimaryContainer to primaryContainer), "on secondary" to (onSecondary to secondary), "on secondary container" to (onSecondaryContainer to secondaryContainer), "on tertiary container" to (onTertiaryContainer to tertiaryContainer), "on error" to (onError to error)) +
                listOf("surface" to surface, "card" to surfaceContainerLowest, "low" to surfaceContainerLow, "container" to surfaceContainer, "room" to c.room, "soft" to c.soft).flatMap { (n, on) -> listOf("text on $n" to (onSurface to on), "quiet text on $n" to (onSurfaceVariant to on), "primary on $n" to (primary to on), "error on $n" to (error to on)) }
            for ((name, p) in pairs) assertWithMessage("$look: $name").that(contrast(p.first, p.second)).isAtLeast(4.5f)
        }
    }

    @Test fun `moods mean the same in every look and differ in lightness`() {
        assertThat(looks.map { colorsOf(it).moods }.toSet()).hasSize(1)
        assertThat(Moods.zipWithNext().all { (a, b) -> kotlin.math.abs(a.luminance() - b.luminance()) > .05f }).isTrue()
    }
}
