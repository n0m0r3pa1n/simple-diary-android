package probe

import android.util.Log
import androidx.compose.ui.text.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.*
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test

class LineHeightProbe {
    @Test fun combos() {
        val c = InstrumentationRegistry.getInstrumentation().targetContext; val m = TextMeasurer(createFontFamilyResolver(c), Density(1f), LayoutDirection.Ltr)
        val t = buildAnnotatedString { append("ред\nред\n"); withStyle(SpanStyle(fontSize = 155.sp, color = Color.Transparent)) { append("!") }; withStyle(SpanStyle(fontSize = 0.01.sp)) { append("[x](photo:1)") }; append("\nред\nред"); addStyle(SpanStyle(fontSize = 28.sp), 0, 3) }
        for ((mn, mo) in listOf("fixed" to LineHeightStyle.Mode.Fixed, "min" to LineHeightStyle.Mode.Minimum)) for ((an, al) in listOf("center" to LineHeightStyle.Alignment.Center, "prop" to LineHeightStyle.Alignment.Proportional)) for ((tn, tr) in listOf("none" to LineHeightStyle.Trim.None, "both" to LineHeightStyle.Trim.Both)) for (pad in listOf(false, true)) {
            val l = m.measure(t, TextStyle(fontSize = 17.sp, lineHeight = 27.sp, lineHeightStyle = LineHeightStyle(al, tr, mo), platformStyle = PlatformTextStyle(includeFontPadding = pad)))
            Log.i("LH", "$mn $an $tn pad=$pad -> " + (0 until l.lineCount).joinToString { "%.0f".format(l.getLineBottom(it) - l.getLineTop(it)) })
        }
        val l = m.measure(t, TextStyle(fontSize = 17.sp)); Log.i("LH", "natural -> " + (0 until l.lineCount).joinToString { "%.0f".format(l.getLineBottom(it) - l.getLineTop(it)) })
    }
}
