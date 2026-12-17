package com.nmp90.mysimplediary.uitesting

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.unit.Density
import com.google.common.truth.Truth.assertWithMessage
import com.nmp90.mysimplediary.ui.DiaryLook
import com.nmp90.mysimplediary.ui.DiaryTheme
import java.util.Locale

/** How a screen is looked at in a test. */
data class View(val name: String, val look: DiaryLook = DiaryLook(), val language: String = "en", val letters: Float = 1f)

/** The app's theme, language and letter size around a screen, the same on a device and in pictures. */
@Composable fun Dressed(view: View = View("sage"), content: @Composable () -> Unit) {
    val outer = LocalContext.current
    val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag(if (view.language == "bg") "bg-BG" else "en-US")); fontScale = view.letters }
    CompositionLocalProvider(LocalConfiguration provides config, LocalContext provides Speaking(outer, config), LocalDensity provides Density(LocalDensity.current.density, view.letters)) {
        DiaryTheme(view.look) { Surface(color = MaterialTheme.colorScheme.surface) { Box(Modifier) { content() } } }
    }
}

/** The same context with resources in another language. Keeps the activity reachable, which some components look for. */
private class Speaking(base: Context, config: Configuration) : android.content.ContextWrapper(base) { private val own = base.createConfigurationContext(config).resources; override fun getResources() = own }

/** What is on the screen. A slow machine may need a while before the first of it is there. */
private fun SemanticsNodeInteractionsProvider.screens(): List<SemanticsNode> { repeat(60) { try { return onAllNodes(isRoot()).fetchSemanticsNodes() } catch (_: IllegalStateException) { Thread.sleep(250) } }; return onAllNodes(isRoot()).fetchSemanticsNodes() }

/** Everything that can be pressed is at least 48 dp and says what it is. */
fun SemanticsNodeInteractionsProvider.checkAccessible(minimum: Float = 48f) {
    val bad = ArrayList<String>()
    fun name(n: SemanticsNode): String = (n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).joinToString(" ").trim()
    fun look(n: SemanticsNode) {
        val pressed = n.config.getOrNull(SemanticsActions.OnClick) != null && n.config.getOrNull(SemanticsProperties.Disabled) == null && n.config.none { it.key.name == "LinkTestMarker" } // links inside a text are read out and pressed as a part of it
        // What is scrolled out of sight has no size yet and is checked by the pictures that show it.
        if (pressed && !n.boundsInRoot.isEmpty) {
            val d = n.layoutInfo.density.density; val b = n.touchBoundsInRoot
            if (name(n).isEmpty() && n.config.getOrNull(SemanticsProperties.EditableText) == null) bad += "something at ${n.boundsInRoot} can be pressed but has no name"
            if (b.width / d + .5f < minimum || b.height / d + .5f < minimum) bad += "\"${name(n)}\" is ${(b.width / d).toInt()} by ${(b.height / d).toInt()} dp"
        }
        n.children.forEach(::look)
    }
    screens().forEach(::look)
    assertWithMessage("accessibility").that(bad).isEmpty()
}

fun isHeading() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
