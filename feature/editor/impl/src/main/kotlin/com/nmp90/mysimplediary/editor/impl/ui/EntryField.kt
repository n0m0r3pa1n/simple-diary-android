package com.nmp90.mysimplediary.editor.impl.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.Layout
import android.text.Selection
import android.text.Spanned
import android.text.TextPaint
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.MetricAffectingSpan
import android.text.style.ReplacementSpan
import android.text.style.StrikethroughSpan
import android.text.style.UnderlineSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.compose.ui.graphics.toArgb
import com.nmp90.mysimplediary.editor.impl.R
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.markdown.Markdown.Kind
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.richtext.Inks
import com.nmp90.mysimplediary.richtext.ListSigns
import kotlin.math.hypot

/** What the words look like. [size] is in sp. With [source] everything is shown as plain Markdown in letters of one width. */
internal data class FieldLook(val regular: Typeface, val bold: Typeface, val size: Float, val inks: Inks, val source: Boolean = false)

/**
 * Where an entry is written. The text in it is the Markdown source itself, so a keyboard, undo and copying work on what is really there. The signs are
 * only not drawn, except on the line being written; after a change the marks are found again only on the lines that changed.
 */
@SuppressLint("ViewConstructor", "AppCompatCustomView", "WrongConstant")
internal class EntryField(context: Context, initial: String, private var look: FieldLook) : EditText(context) {
    private interface Ours
    private class Hide : ReplacementSpan(), Ours {
        override fun getSize(p: Paint, t: CharSequence?, s: Int, e: Int, fm: Paint.FontMetricsInt?) = 0
        override fun draw(c: Canvas, t: CharSequence?, s: Int, e: Int, x: Float, top: Int, y: Int, b: Int, p: Paint) = Unit
    }
    /** A point or a box in place of the signs of a list. */
    private class Sign(val done: Boolean?, val inks: Inks) : ReplacementSpan(), Ours {
        override fun getSize(p: Paint, t: CharSequence?, s: Int, e: Int, fm: Paint.FontMetricsInt?) = ListSigns.indent(p.textSize).toInt()
        override fun draw(c: Canvas, t: CharSequence?, s: Int, e: Int, x: Float, top: Int, y: Int, b: Int, p: Paint) = if (done == null) ListSigns.bullet(c, x, y.toFloat(), p.textSize, inks) else ListSigns.box(c, x, y.toFloat(), p.textSize, done, inks)
    }
    /** Holds the place of a photo. */
    private class Frame(val width: Int, val height: Int, val inks: Inks) : ReplacementSpan(), Ours {
        override fun getSize(p: Paint, t: CharSequence?, s: Int, e: Int, fm: Paint.FontMetricsInt?): Int { fm?.let { it.ascent = -height; it.top = -height; it.descent = 0; it.bottom = 0 }; return width }
        override fun draw(c: Canvas, t: CharSequence?, s: Int, e: Int, x: Float, top: Int, y: Int, b: Int, p: Paint) { val r = height * .1f; val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inks.quiet.copy(alpha = .2f).toArgb() }; c.drawRoundRect(x, (y - height).toFloat(), x + width, y.toFloat(), r, r, paint) }
    }
    private class Voice(val face: Typeface?, val scale: Float = 1f, val lean: Boolean = false) : MetricAffectingSpan(), Ours {
        override fun updateMeasureState(p: TextPaint) = updateDrawState(p)
        override fun updateDrawState(p: TextPaint) { if (face != null) p.typeface = face; p.textSize *= scale; if (lean) p.textSkewX = -.2f }
    }
    private class Ink(c: Int) : ForegroundColorSpan(c), Ours
    private class Strike : StrikethroughSpan(), Ours
    private class Under : UnderlineSpan(), Ours
    private class Margin(rest: Int) : LeadingMarginSpan.Standard(0, rest), Ours

    var onText: (String) -> Unit = {}
    var onPlace: (Int, Int) -> Unit = { _, _ -> }
    /** How high the words stand, for what is drawn behind them. */
    var onHeight: (Int) -> Unit = {}

    private val dp get() = resources.displayMetrics.density
    private var ready = false; private var self = false
    private var from = 0; private var upTo = 0; private var newline = -1
    private var activeStart = -1; private var activeEnd = -1; private var told = -1

    val words: String get() = editableText.toString()
    val start get() = minOf(selectionStart, selectionEnd).coerceAtLeast(0)
    val end get() = maxOf(selectionStart, selectionEnd).coerceAtLeast(0)

    init {
        id = R.id.entry_field; background = null; gravity = Gravity.TOP; (SIDE * dp).toInt().let { setPadding(it, (4 * dp).toInt(), it, (24 * dp).toInt()) }
        // The words are kept by the diary, and a long entry would not fit in what the system keeps for a closed screen.
        isSaveEnabled = false
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
        imeOptions = EditorInfo.IME_FLAG_NO_FULLSCREEN or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        breakStrategy = Layout.BREAK_STRATEGY_SIMPLE; hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
        setEditableFactory(object : Editable.Factory() { override fun newEditable(source: CharSequence): Editable = QuietEditable(source) })
        dress(); setText(initial)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, st: Int, c: Int, a: Int) = Unit
            override fun onTextChanged(s: CharSequence, st: Int, before: Int, count: Int) { from = st; upTo = st + count; newline = if (!self && before == 0 && count == 1 && s[st] == '\n') st else -1 }
            override fun afterTextChanged(s: Editable) {
                restyle(s, from, upTo)
                val at = newline; newline = -1
                if (at >= 0) Markdown.afterNewline(s, at)?.let { put(s, it) }
                if (!self) { onText(words); onPlace(start, end) }
            }
        })
        ready = true; restyle(editableText, 0, editableText.length)
    }

    private fun dress() {
        typeface = if (look.source) Typeface.MONOSPACE else look.regular; setTextSize(TypedValue.COMPLEX_UNIT_SP, if (look.source) look.size * .88f else look.size)
        setTextColor(look.inks.text.toArgb()); setHintTextColor(look.inks.quiet.toArgb()); setLinkTextColor(look.inks.accent.toArgb()); highlightColor = look.inks.accent.copy(alpha = .28f).toArgb()
        setLineSpacing(textSize * LINE - paint.getFontMetricsInt(null), 1f)
        if (Build.VERSION.SDK_INT >= 29) textCursorDrawable = android.graphics.drawable.GradientDrawable().apply { setColor(look.inks.accent.toArgb()); setSize((2 * dp).toInt(), 0); cornerRadius = dp }
    }
    fun look(new: FieldLook) { if (new == look) return; look = new; dress(); restyle(editableText, 0, editableText.length) }

    private fun restyle(s: Editable, a0: Int, b0: Int) {
        if (!ready) return
        val a = Markdown.lineStart(s, a0); val b = Markdown.lineEnd(s, b0)
        for (o in s.getSpans(a, b, Ours::class.java)) if (s.getSpanStart(o) >= a && s.getSpanEnd(o) <= b) s.removeSpan(o)
        // While nobody writes there is no line to open, and the page is simply read.
        if (isFocused) { activeStart = Markdown.lineStart(s, start); activeEnd = Markdown.lineEnd(s, end) } else { activeStart = -1; activeEnd = -1 }
        if (look.source) return
        val out = ArrayList<Markdown.Span>(); var i = a
        while (true) { val e = Markdown.lineEnd(s, i); Markdown.lineSpans(s, i, e, out); if (e >= b) break; i = e + 1 }
        val inks = look.inks; val indent = ListSigns.indent(textSize).toInt()
        fun put(o: Any, x: Int, y: Int) { if (x < y) s.setSpan(o, x, y, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        for (p in out) {
            val open = activeStart >= 0 && p.start <= activeEnd && p.end >= activeStart
            // The margin goes first: the sign after it is what makes the system lay the line out again.
            fun list(sign: Sign?) { put(Margin(indent), p.start, p.end); if (!open && sign != null) put(sign, p.start, p.start + Markdown.prefixLength(s.subSequence(p.start, p.end))) }
            when (p.kind) {
                Kind.H1, Kind.H2, Kind.H3 -> put(Voice(look.bold, EntryFont.HEADINGS[p.kind.ordinal]), p.start, p.end)
                Kind.BOLD -> put(Voice(look.bold), p.start, p.end)
                Kind.ITALIC -> put(Voice(null, lean = true), p.start, p.end)
                Kind.STRIKE -> put(Strike(), p.start, p.end)
                Kind.LINK -> { put(Ink(inks.accent.toArgb()), p.start, p.end); put(Under(), p.start, p.end) }
                Kind.QUOTE -> put(Ink(inks.quiet.toArgb()), p.start, p.end)
                Kind.MARKER -> put(if (open) Ink(inks.quiet.toArgb()) else Hide(), p.start, p.end)
                Kind.BULLET -> list(Sign(null, inks))
                Kind.CHECK_OPEN -> list(Sign(false, inks))
                Kind.CHECK_DONE -> { put(Ink(inks.quiet.toArgb()), p.start, p.end); list(Sign(true, inks)) }
                Kind.NUMBER -> list(null)
                Kind.PHOTO -> if (!open && width > 0) put(Frame(width - paddingLeft - paddingRight, (178 * dp).toInt(), inks), p.start, p.end)
                Kind.TABLE -> put(Voice(Typeface.MONOSPACE, .85f), p.start, p.end)
            }
        }
    }

    /** Opens the line where the cursor has come and closes the one it has left. */
    private fun follow() {
        val s = editableText ?: return; val na = if (isFocused) Markdown.lineStart(s, start) else -1; val nb = if (isFocused) Markdown.lineEnd(s, end) else -1
        if (na == activeStart && nb == activeEnd) return
        val oa = activeStart; val ob = activeEnd
        if (na >= 0) restyle(s, na, nb)
        if (oa >= 0) restyle(s, oa.coerceAtMost(s.length), ob.coerceAtMost(s.length))
    }
    override fun onSelectionChanged(a: Int, b: Int) { super.onSelectionChanged(a, b); if (ready && !self) { follow(); onPlace(start, end) } }
    override fun onFocusChanged(focused: Boolean, direction: Int, previous: Rect?) { super.onFocusChanged(focused, direction, previous); if (ready) follow() }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { super.onSizeChanged(w, h, ow, oh); if (w != ow) post { restyle(editableText, 0, editableText.length) } }
    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) { super.onLayout(changed, l, t, r, b); val h = layout?.height ?: 0; if (h != told) { told = h; post { onHeight(h) } } }

    private var soon = false
    /** Takes the cursor and brings the keyboard, as soon as the window is there to have one. */
    fun write() { soon = true; post { if (requestFocus() && hasWindowFocus()) { soon = false; showKeyboard() } } }
    override fun onWindowFocusChanged(has: Boolean) { super.onWindowFocusChanged(has); if (has && soon) post { soon = false; requestFocus(); showKeyboard() } }

    private var dx = 0f; private var dy = 0f
    @SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) { dx = e.x; dy = e.y }
        val l = layout
        if (e.actionMasked == MotionEvent.ACTION_UP && l != null && hypot(e.x - dx, e.y - dy) < 8 * dp && e.eventTime - e.downTime < 400 && e.y - paddingTop <= l.height) {
            val at = l.getLineStart(l.getLineForVertical((e.y - paddingTop).toInt())); val s = editableText
            if (e.x - paddingLeft < ListSigns.indent(textSize) && s.getSpans(at, at + 1, Sign::class.java).any { it.done != null }) Markdown.toggleCheck(s, at)?.let {
                val c = MotionEvent.obtain(e); c.action = MotionEvent.ACTION_CANCEL; super.onTouchEvent(c); c.recycle()
                apply(Markdown.Edit(it, selectionStart, selectionEnd)); return true
            }
        }
        return super.onTouchEvent(e)
    }

    /** For those who do not see the boxes: "Tick" among the actions while the cursor is on such a line. */
    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info); val s = editableText ?: return
        if (Markdown.toggleCheck(s, start) != null) info.addAction(AccessibilityNodeInfo.AccessibilityAction(R.id.entry_tick, context.getString(if (Markdown.shape(s, start, start).block == Markdown.Block.Check && s[Markdown.lineStart(s, start) + 3] == ' ') R.string.editor_tick else R.string.editor_untick)))
    }
    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (action == R.id.entry_tick) { Markdown.toggleCheck(editableText, start)?.let { apply(Markdown.Edit(it, start, end)) }; return true }
        return super.performAccessibilityAction(action, arguments)
    }

    private fun put(s: Editable, edit: Markdown.Edit) { self = true; difference(s.toString(), edit.text) { a, b, w -> s.replace(a, b, w) }; Selection.setSelection(s, edit.selStart.coerceAtMost(s.length), edit.selEnd.coerceAtMost(s.length)); self = false; follow() }
    /** A change made by a button. It is one step for undo. */
    fun apply(edit: Markdown.Edit) { put(editableText, edit); onText(words); onPlace(start, end) }

    /** What the eye sees, with hidden marks left out, for tests. */
    fun shown(): String {
        val s = editableText; val out = StringBuilder(); var i = 0
        while (i < s.length) {
            val o = s.getSpans(i, i + 1, Ours::class.java).firstOrNull { (it is Hide || it is Sign || it is Frame) && s.getSpanStart(it) == i }
            if (o == null) out.append(s[i++]) else { if (o is Sign) out.append(when (o.done) { null -> "• "; true -> "☑ "; false -> "☐ " }) else if (o is Frame) out.append("▭"); i = s.getSpanEnd(o) }
        }
        return out.toString()
    }

    companion object { private const val LINE = 1.5f; /** Between the words and the edge of the screen, in dp. Inside the field, so that a box near the edge is easy to press. */ const val SIDE = 20 }
}

/** Smallest replacement that turns [old] into [new]: keeps undo steps and spans intact. */
internal inline fun difference(old: CharSequence, new: CharSequence, replace: (start: Int, end: Int, with: String) -> Unit) {
    var a = 0; val m = minOf(old.length, new.length)
    while (a < m && old[a] == new[a]) a++
    var b = 0
    while (b < m - a && old[old.length - 1 - b] == new[new.length - 1 - b]) b++
    if (a < old.length - b || a < new.length - b) replace(a, old.length - b, new.substring(a, new.length - b))
}
