package com.nmp90.mysimplediary.editor.impl.ui

import android.graphics.Typeface
import android.text.DynamicLayout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.richtext.EntryText
import com.nmp90.mysimplediary.richtext.Inks
import com.nmp90.mysimplediary.uitesting.Dressed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SAMPLE = "# Спокойна *неделя*\nСпах до **късно**, виж [снимките](https://x.bg) и ~~мокро~~ _ясно_ ^_^\n\n- [x] кафе с **Ана**\n- [ ] без екрани\n## После\n- хляб\n1. първо\n2. *второ*\n> Градът беше тих.\n| ден | **час** |\n2 * 3 = 6, a_b_c #дълъг_таг https://x.bg/a_b"

@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [35], qualifiers = "w390dp-h844dp-440dpi")
class SameLookTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val look = FieldLook(Typeface.DEFAULT, Typeface.DEFAULT_BOLD, 17f, Inks(Color.Black, Color.Gray, Color.Blue, Color.White))

    /** The journal and the day show an entry without the field. A person must not see a difference. */
    @Test fun `an entry reads the same as it was written`() {
        val written = compose.runOnUiThread { EntryField(compose.activity, SAMPLE, look).shown() }
        compose.setContent { Dressed { Column { EntryText(SAMPLE) } } }
        val read = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes().map { n -> n.config.getOrNull(SemanticsProperties.Text)!!.joinToString("") { it.text } }
        assertThat(read.joinToString("\n").replace(Regex("(?m)^(\\d+\\. )\n"), "$1")).isEqualTo(written.lines().filter(String::isNotEmpty).joinToString("\n") { it.removePrefix("• ").removePrefix("☐ ").removePrefix("☑ ") })
    }

    /** Counts how often the system measures it, which is what laying a line out again costs. */
    private class Counted(val times: IntArray) : MetricAffectingSpan() { override fun updateMeasureState(p: TextPaint) { times[0]++ }; override fun updateDrawState(p: TextPaint) = Unit }
    private fun measuredAgain(text: SpannableStringBuilder): Int {
        val times = IntArray(1); for (i in 0 until 200) text.append("ред номер $i\n"); for (i in 100 until 200) text.indexOf("номер $i\n").let { text.setSpan(Counted(times), it, it + 5, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE) }
        val layout = DynamicLayout.Builder.obtain(text, TextPaint(), 500).build(); times[0] = 0; text.insert(1, "б"); assertThat(layout.lineCount).isEqualTo(201); return times[0]
    }
    /** Without [QuietEditable] a letter at the beginning of a long entry makes the system lay out every marked line after it. */
    @Test fun `a letter does not disturb the marks after it`() { assertThat(measuredAgain(QuietEditable(""))).isEqualTo(0); assertThat(measuredAgain(SpannableStringBuilder())).isAtLeast(100) }
}
