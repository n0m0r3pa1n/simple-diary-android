package probe

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.text.*
import android.text.style.*
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import probe.Markdown.Kind

/** Variant B: the platform EditText. Its text is plain Markdown too; spans are redone only on the lines that changed. */
@SuppressLint("ViewConstructor", "AppCompatCustomView")
class SpanEditor(context: Context, initial: String) : EditText(context), EditorHandle {
    private interface Ours
    private class Hide : ReplacementSpan(), Ours {
        override fun getSize(p: Paint, t: CharSequence?, s: Int, e: Int, fm: Paint.FontMetricsInt?) = 0
        override fun draw(c: Canvas, t: CharSequence?, s: Int, e: Int, x: Float, top: Int, y: Int, b: Int, p: Paint) = Unit
    }
    private class Glyph(val g: String) : ReplacementSpan(), Ours {
        override fun getSize(p: Paint, t: CharSequence?, s: Int, e: Int, fm: Paint.FontMetricsInt?) = p.measureText(g).toInt()
        override fun draw(c: Canvas, t: CharSequence?, s: Int, e: Int, x: Float, top: Int, y: Int, b: Int, p: Paint) = c.drawText(g, x, y.toFloat(), p)
    }
    private class Photo(val w: Int, val h: Int) : ReplacementSpan(), Ours {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD99F6C.toInt() }
        override fun getSize(p: Paint, t: CharSequence?, s: Int, e: Int, fm: Paint.FontMetricsInt?): Int { fm?.let { it.ascent = -h; it.top = -h; it.descent = 0; it.bottom = 0 }; return w }
        override fun draw(c: Canvas, t: CharSequence?, s: Int, e: Int, x: Float, top: Int, y: Int, b: Int, p: Paint) = c.drawRoundRect(x, (y - h).toFloat(), x + w, y.toFloat(), 40f, 40f, paint)
    }
    private class Size(f: Float) : RelativeSizeSpan(f), Ours
    private class Style(s: Int) : StyleSpan(s), Ours
    private class Ink(c: Int) : ForegroundColorSpan(c), Ours
    private class Strike : StrikethroughSpan(), Ours

    private val dp = resources.displayMetrics.density
    private var ready = false; private var self = false
    private var from = 0; private var upTo = 0; private var newline = -1
    private var activeStart = 0; private var activeEnd = 0

    init {
        background = null; setBackgroundColor(0xFFE3EEE5.toInt()); gravity = Gravity.TOP; setTextColor(0xFF1B1D1B.toInt()); textSize = 17f; setLineSpacing(6 * dp, 1f)
        val p = (20 * dp).toInt(); setPadding(p, p, p, p); isVerticalScrollBarEnabled = true
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
        if (android.os.Build.VERSION.SDK_INT >= 23) { breakStrategy = Layout.BREAK_STRATEGY_SIMPLE; hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE }
        setEditableFactory(object : Editable.Factory() { override fun newEditable(source: CharSequence): Editable = QuietEditable(source) })
        setText(initial)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, st: Int, c: Int, a: Int) = Unit
            override fun onTextChanged(s: CharSequence, st: Int, before: Int, count: Int) { from = st; upTo = st + count; newline = if (!self && before == 0 && count == 1 && s[st] == '\n') st else -1 }
            override fun afterTextChanged(s: Editable) {
                restyle(s, from, upTo)
                val at = newline; newline = -1
                if (at >= 0) Markdown.afterNewline(s, at)?.let { e -> self = true; diff(s.toString(), e.text) { a, b, w -> s.replace(a, b, w) }; Selection.setSelection(s, e.selStart); self = false }
            }
        })
        ready = true
        post { restyle(editableText, 0, editableText.length) }
    }

    private fun restyle(s: Editable, a0: Int, b0: Int) {
        if (!ready) return
        val a = Markdown.lineStart(s, a0); val b = Markdown.lineEnd(s, b0)
        for (o in s.getSpans(a, b, Ours::class.java)) if (s.getSpanStart(o) >= a && s.getSpanEnd(o) <= b) s.removeSpan(o)
        val out = ArrayList<Markdown.Span>(); var i = a
        while (true) { val e = Markdown.lineEnd(s, i); Markdown.lineSpans(s, i, e, out); if (e >= b) break; i = e + 1 }
        val ss = selectionStart.coerceAtLeast(0); val se = selectionEnd.coerceAtLeast(0)
        activeStart = Markdown.lineStart(s, minOf(ss, se)); activeEnd = Markdown.lineEnd(s, maxOf(ss, se))
        fun put(o: Any, x: Int, y: Int) { if (x < y) s.setSpan(o, x, y, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        for (p in out) {
            val on = p.start <= activeEnd && p.end >= activeStart
            when (p.kind) {
                Kind.H1 -> { put(Size(1.65f), p.start, p.end); put(Style(Typeface.BOLD), p.start, p.end) }
                Kind.H2 -> { put(Size(1.3f), p.start, p.end); put(Style(Typeface.BOLD), p.start, p.end) }
                Kind.H3 -> { put(Size(1.12f), p.start, p.end); put(Style(Typeface.BOLD), p.start, p.end) }
                Kind.BOLD -> put(Style(Typeface.BOLD), p.start, p.end)
                Kind.ITALIC -> put(Style(Typeface.ITALIC), p.start, p.end)
                Kind.STRIKE -> put(Strike(), p.start, p.end)
                Kind.QUOTE -> put(Ink(0xFF3F6A57.toInt()), p.start, p.end)
                Kind.MARKER -> put(if (on) Ink(0xFF8D958E.toInt()) else Hide(), p.start, p.end)
                Kind.BULLET -> if (!on) put(Glyph("•  "), p.start, p.start + 2)
                Kind.CHECK_OPEN -> if (!on) put(Glyph("☐  "), p.start, p.start + 6)
                Kind.CHECK_DONE -> { put(Ink(0xFF4A524C.toInt()), p.start, p.end); if (!on) put(Glyph("☑  "), p.start, p.start + 6) }
                Kind.PHOTO -> if (!on) put(Photo((width - paddingLeft - paddingRight).coerceAtLeast(1), (178 * dp).toInt()), p.start, p.end)
                Kind.NUMBER -> Unit
            }
        }
    }

    override fun onSelectionChanged(a: Int, b: Int) {
        super.onSelectionChanged(a, b)
        if (!ready || self) return
        val s = editableText ?: return; val na = Markdown.lineStart(s, minOf(a, b)); val nb = Markdown.lineEnd(s, maxOf(a, b))
        if (na == activeStart && nb == activeEnd) return
        val oa = activeStart.coerceAtMost(s.length); val ob = activeEnd.coerceAtMost(s.length)
        restyle(s, na, nb); restyle(s, oa, ob)
    }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { super.onSizeChanged(w, h, ow, oh); if (w != ow) post { restyle(editableText, 0, editableText.length) } }

    private var dx = 0f; private var dy = 0f
    @SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) { dx = e.x; dy = e.y }
        if (e.actionMasked == MotionEvent.ACTION_UP && Math.hypot((e.x - dx).toDouble(), (e.y - dy).toDouble()) < 8 * dp) {
            val l = layout; val line = l.getLineForVertical((e.y - paddingTop + scrollY).toInt()); val at = l.getLineStart(line); val s = editableText
            if (e.x - paddingLeft < 30 * dp && s.getSpans(at, at + 1, Glyph::class.java).isNotEmpty()) Markdown.toggleCheck(s, at)?.let {
                val c = MotionEvent.obtain(e); c.action = MotionEvent.ACTION_CANCEL; super.onTouchEvent(c); c.recycle()
                apply(Markdown.Edit(it, selectionStart, selectionEnd)); return true
            }
        }
        return super.onTouchEvent(e)
    }

    override val inputView: View get() = this
    override val text: String @JvmName("plainText") get() = editableText.toString()
    override val selStart get() = minOf(selectionStart, selectionEnd)
    override val selEnd get() = maxOf(selectionStart, selectionEnd)
    override fun select(start: Int, end: Int) = setSelection(start, end)
    override fun apply(edit: Markdown.Edit) { val s = editableText; self = true; diff(s.toString(), edit.text) { a, b, w -> s.replace(a, b, w) }; self = false; setSelection(edit.selStart, edit.selEnd); restyle(s, edit.selStart, edit.selEnd) }
    override fun undo() { onTextContextMenuItem(android.R.id.undo) }
    override fun redo() { onTextContextMenuItem(android.R.id.redo) }
    override fun focus() { requestFocus() }
    override fun rectOf(offset: Int): RectF? {
        val l = layout ?: return null; val s = editableText
        if (offset >= s.length || s.getSpans(offset, offset + 1, Hide::class.java).any { s.getSpanStart(it) <= offset && s.getSpanEnd(it) > offset }) return null
        val line = l.getLineForOffset(offset); val x = l.getPrimaryHorizontal(offset); val y = (paddingTop - scrollY).toFloat()
        return RectF(x + paddingLeft, l.getLineTop(line) + y, x + paddingLeft + 10 * dp, l.getLineBottom(line) + y)
    }
    override fun visibleText(): String {
        val s = editableText; val sb = StringBuilder(); var i = 0
        while (i < s.length) {
            val o = s.getSpans(i, i + 1, Ours::class.java).firstOrNull { (it is Hide || it is Glyph || it is Photo) && s.getSpanStart(it) == i }
            if (o == null) sb.append(s[i++]) else { if (o is Glyph) sb.append(o.g.trimEnd()).append(' ') else if (o is Photo) sb.append('​'); i = s.getSpanEnd(o) }
        }
        return sb.toString()
    }
}
