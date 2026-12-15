@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package probe

import android.content.Context
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import probe.Markdown.Kind

/**
 * One Compose text field. The state holds plain Markdown; everything pretty happens in the output step.
 * [remove] true is variant A: marks are taken out of the shown text. False is variant C: nothing is taken out,
 * marks are only made invisible and as good as zero wide, so every position in the text is also a position on screen.
 */
class ComposeEditor(context: Context, initial: String, private val remove: Boolean) : EditorHandle {
    private val state = TextFieldState(initial, TextRange(0))
    private val focusRequester = FocusRequester()
    private var layout: (() -> TextLayoutResult?)? = null
    private val scroll = ScrollState(0)
    /** Source ranges removed or replaced on screen, refreshed by every output pass. */
    private var cuts: List<IntArray> = emptyList()
    private var shown: String = initial

    val view = ComposeView(context).apply { setContent { Field() } }
    override val inputView: View get() = view.getChildAt(0)
    override val text get() = state.text.toString()
    override val selStart get() = state.selection.min
    override val selEnd get() = state.selection.max
    override fun select(start: Int, end: Int) = state.edit { selection = TextRange(start, end) }
    override fun apply(edit: Markdown.Edit) = state.edit { diff(asCharSequence().toString(), edit.text) { a, b, w -> replace(a, b, w) }; selection = TextRange(edit.selStart, edit.selEnd) }
    override fun undo() = state.undoState.undo()
    override fun redo() = state.undoState.redo()
    override fun focus() { focusRequester.requestFocus() }
    override fun visibleText(): String {
        if (remove) return shown
        val t = state.text; val sb = StringBuilder(t); for (p in Markdown.spans(t).asReversed()) if (!isActive(t, p.start, p.end)) when (p.kind) {
            Kind.MARKER -> sb.delete(p.start, p.end); Kind.BULLET -> sb.replace(p.start, p.start + 2, "• "); Kind.CHECK_OPEN -> sb.replace(p.start, p.start + 6, "☐ "); Kind.CHECK_DONE -> sb.replace(p.start, p.start + 6, "☑ "); Kind.PHOTO -> sb.replace(p.start, p.end, "\u200B"); else -> Unit }
        return sb.toString()
    }
    private fun isActive(t: CharSequence, s: Int, e: Int) = Markdown.lineStart(t, s) <= state.selection.max && Markdown.lineEnd(t, e) >= state.selection.min

    private fun toShown(src: Int): Int { var d = 0; for (c in cuts) { if (src >= c[1]) d += c[2] - (c[1] - c[0]) else if (src > c[0]) return c[0] + d } ; return src + d }
    override fun rectOf(offset: Int): RectF? {
        val l = layout?.invoke() ?: return null
        if (cuts.any { offset >= it[0] && offset < it[1] && it[2] == 0 }) return null
        val o = toShown(offset); if (o >= l.layoutInput.text.length) return null
        val r = l.getBoundingBox(o); val pad = 20 * view.resources.displayMetrics.density; val y = pad - scroll.value
        return RectF(r.left + pad, r.top + y, r.right + pad, r.bottom + y)
    }

    private val output = OutputTransformation {
        val src = asCharSequence().toString(); val sel = selection
        val all = Markdown.spans(src); val edits = ArrayList<IntArray>()
        fun active(s: Int, e: Int) = Markdown.lineStart(src, s) <= sel.max && Markdown.lineEnd(src, e) >= sel.min
        val with = HashMap<Int, String>()
        if (remove) for (p in all) if (!active(p.start, p.end)) when (p.kind) {
            Kind.MARKER -> edits += intArrayOf(p.start, p.end, 0)
            Kind.BULLET -> { edits += intArrayOf(p.start, p.start + 2, 2); with[p.start] = "• " }
            Kind.CHECK_OPEN, Kind.CHECK_DONE -> { edits += intArrayOf(p.start, p.start + 6, 2); with[p.start] = if (p.kind == Kind.CHECK_OPEN) "☐ " else "☑ " }
            // A paragraph with its own style already breaks the line on both sides, so the newlines around it are dropped on screen.
            Kind.PHOTO -> { val a = if (p.start > 0) p.start - 1 else 0; val b = if (p.end < src.length) p.end + 1 else p.end; edits += intArrayOf(a, b, 1); with[a] = "\u200B" }
            else -> Unit
        }
        for (e in edits.asReversed()) replace(e[0], e[1], with[e[0]] ?: "")
        cuts = edits
        for (p in all) {
            val a = toShown(p.start); val b = toShown(p.end); if (a >= b && p.kind != Kind.PHOTO) continue
            when (p.kind) {
                Kind.H1 -> addStyle(SpanStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold), a, b)
                Kind.H2 -> addStyle(SpanStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), a, b)
                Kind.H3 -> addStyle(SpanStyle(fontSize = 19.sp, fontWeight = FontWeight.ExtraBold), a, b)
                Kind.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.ExtraBold), a, b)
                Kind.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), a, b)
                Kind.STRIKE -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), a, b)
                Kind.MARKER -> addStyle(if (remove || active(p.start, p.end)) SpanStyle(color = Color(0xFF8D958E)) else GONE, a, b)
                Kind.CHECK_DONE, Kind.CHECK_OPEN -> {
                    if (p.kind == Kind.CHECK_DONE) addStyle(SpanStyle(color = Color(0xFF4A524C)), a, b)
                    if (!remove && !active(p.start, p.end)) addStyle(SpanStyle(color = Color.Transparent), a, a + 6)
                }
                Kind.BULLET -> if (!remove && !active(p.start, p.end)) addStyle(SpanStyle(color = Color.Transparent), a, a + 2)
                Kind.QUOTE -> addStyle(SpanStyle(color = Color(0xFF3F6A57)), a, b)
                Kind.PHOTO -> if (!remove) { if (!active(p.start, p.end)) { addStyle(SpanStyle(color = Color.Transparent, fontSize = 155.sp), a, a + 1); addStyle(GONE, a + 1, b) } }
                    else if (!active(p.start, p.end)) { val at = toShown(p.start); addStyle(ParagraphStyle(lineHeight = PHOTO_SP.sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Bottom, LineHeightStyle.Trim.None)), at, at + 1) }
                else -> Unit
            }
        }
        shown = asCharSequence().toString()
    }

    private val input = InputTransformation {
        if (changes.changeCount == 1) {
            val r = changes.getRange(0)
            if (r.length == 1 && changes.getOriginalRange(0).length == 0 && asCharSequence()[r.min] == '\n') {
                val now = asCharSequence().toString()
                Markdown.afterNewline(now, r.min)?.let { e -> diff(now, e.text) { a, b, w -> replace(a, b, w) }; selection = TextRange(e.selStart) }
            }
        }
    }

    @Composable private fun Field() {
        val density = LocalDensity.current
        Box(Modifier.fillMaxSize().background(Color(0xFFE3EEE5)).pointerInput(Unit) {
            awaitEachGesture {
                val d = awaitFirstDown(pass = PointerEventPass.Initial); val up = waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture
                if ((up.position - d.position).getDistance() < viewConfiguration.touchSlop) checkAt(up.position.x, up.position.y)?.let { up.consume(); d.consume(); apply(it) }
            }
        }) {
            BasicTextField(state, Modifier.fillMaxSize().focusRequester(focusRequester), inputTransformation = input, outputTransformation = output, scrollState = scroll,
                textStyle = if (remove) TextStyle(fontSize = 17.sp, lineHeight = 27.sp, color = Color(0xFF1B1D1B)) else TextStyle(fontSize = 17.sp, color = Color(0xFF1B1D1B)), onTextLayout = { layout = it },
                decorator = { field -> Box(Modifier.padding(20.dp)) { field() } })
            // Photos cannot live inside the field, so they are laid over the tall empty line that stands in for them.
            var tick by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) { snapshotFlow { state.text to state.selection }.collect { withFrameNanos { }; tick++ } }
            key(tick) {
                for (p in Markdown.spans(state.text)) if (p.kind == Kind.PHOTO && !isActive(state.text, p.start, p.end)) rectOf(p.start)?.let { r ->
                    if (r.height() > with(density) { 60.dp.toPx() }) Box(Modifier.offset { IntOffset(r.left.toInt(), r.top.toInt()) }.size(with(density) { (view.width - r.left * 2).toDp() }, with(density) { r.height().toDp() }).background(Color(0xFFD99F6C)))
                }
            }
            // Bullets and boxes are drawn where their invisible characters are.
            if (!remove) Canvas(Modifier.fillMaxSize().clipToBounds()) {
                val t = state.text; scroll.value
                run { for (p in Markdown.spans(t)) if (!isActive(t, p.start, p.end)) {
                    val r = if (p.kind == Kind.BULLET || p.kind == Kind.CHECK_OPEN || p.kind == Kind.CHECK_DONE) rectOf(p.start) else null
                    if (r == null || r.bottom < 0 || r.top > size.height) continue
                    val cy = r.centerY(); val x = r.left
                    if (p.kind == Kind.BULLET) drawCircle(Color(0xFF3F6A57), 3.dp.toPx(), Offset(x + 4.dp.toPx(), cy)) else {
                        val w = 18.dp.toPx(); val o = Offset(x + 1.dp.toPx(), cy - w / 2); val c = CornerRadius(5.dp.toPx())
                        if (p.kind == Kind.CHECK_DONE) { drawRoundRect(Color(0xFF3F6A57), o, Size(w, w), c); drawLine(Color.White, o + Offset(w * .25f, w * .52f), o + Offset(w * .43f, w * .7f), 2.dp.toPx()); drawLine(Color.White, o + Offset(w * .43f, w * .7f), o + Offset(w * .76f, w * .3f), 2.dp.toPx()) }
                        else drawRoundRect(Color(0xFF4A524C), o, Size(w, w), c, style = Stroke(2.dp.toPx()))
                    }
                } }
            }
        }
    }

    private fun checkAt(x: Float, y: Float): Markdown.Edit? {
        val src = state.text
        for (p in Markdown.spans(src)) if (p.kind == Kind.CHECK_OPEN || p.kind == Kind.CHECK_DONE) {
            val r = rectOf(p.start) ?: continue; val t = 10 * view.resources.displayMetrics.density
            if (x in r.left - t..r.right + t && y in r.top - t / 2..r.bottom + t / 2) return Markdown.Edit(Markdown.toggleCheck(src, p.start)!!, selStart, selEnd)
        }
        return null
    }
    companion object { const val PHOTO_SP = 190; private val GONE = SpanStyle(color = Color.Transparent, fontSize = 0.01.sp) }
}
