package com.nmp90.mysimplediary.editor.impl.ui

import android.text.Editable
import android.text.Selection
import android.text.SpanWatcher
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import java.util.concurrent.ConcurrentHashMap

/**
 * After every typed letter SpannableStringBuilder reports each later span as "changed", only because it moved,
 * and DynamicLayout lays the text out again for each one. The text change itself is reported separately, so these
 * reports are dropped while a replace runs. AndroidX does the same for emoji (androidx.emoji2 SpannableBuilder).
 */
internal class QuietEditable(text: CharSequence) : SpannableStringBuilder(text) {
    private class Quiet(val real: Any) : TextWatcher, SpanWatcher {
        var busy = 0
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = (real as TextWatcher).beforeTextChanged(s, a, b, c)
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = (real as TextWatcher).onTextChanged(s, a, b, c)
        override fun afterTextChanged(s: Editable?) = (real as TextWatcher).afterTextChanged(s)
        override fun onSpanAdded(t: Spannable?, w: Any?, s: Int, e: Int) = (real as SpanWatcher).onSpanAdded(t, w, s, e)
        override fun onSpanRemoved(t: Spannable?, w: Any?, s: Int, e: Int) = (real as SpanWatcher).onSpanRemoved(t, w, s, e)
        override fun onSpanChanged(t: Spannable?, w: Any?, os: Int, oe: Int, ns: Int, ne: Int) { if (busy == 0 || w === Selection.SELECTION_START || w === Selection.SELECTION_END) (real as SpanWatcher).onSpanChanged(t, w, os, oe, ns, ne) }
    }
    private var list: ArrayList<Quiet>? = ArrayList()
    private fun isLayout(o: Any?) = o != null && o is TextWatcher && o is SpanWatcher && layout.getOrPut(o.javaClass) { o.javaClass.name == "android.text.DynamicLayout\$ChangeWatcher" }
    private fun wrapped(o: Any?): Any? = if (isLayout(o)) list?.firstOrNull { it.real === o } ?: o else o

    override fun setSpan(what: Any?, s: Int, e: Int, f: Int) {
        if (isLayout(what)) { val q = list!!.firstOrNull { it.real === what } ?: Quiet(what!!).also { list!!.add(it) }; super.setSpan(q, s, e, f) } else super.setSpan(what, s, e, f)
    }
    override fun removeSpan(what: Any?) { val w = wrapped(what); if (w is Quiet) list?.remove(w); super.removeSpan(w) }
    override fun getSpanStart(what: Any?) = super.getSpanStart(wrapped(what))
    override fun getSpanEnd(what: Any?) = super.getSpanEnd(wrapped(what))
    override fun getSpanFlags(what: Any?) = super.getSpanFlags(wrapped(what))
    @Suppress("UNCHECKED_CAST") override fun <T : Any?> getSpans(s: Int, e: Int, k: Class<T>?): Array<T> {
        if (k == null || !(TextWatcher::class.java.isAssignableFrom(k) || SpanWatcher::class.java.isAssignableFrom(k)) || k.name != "android.text.DynamicLayout\$ChangeWatcher") return super.getSpans(s, e, k)
        val q = super.getSpans(s, e, Quiet::class.java); return (java.lang.reflect.Array.newInstance(k, q.size) as Array<T>).also { a -> q.forEachIndexed { i, x -> a[i] = x.real as T } }
    }
    override fun replace(s: Int, e: Int, t: CharSequence?, ts: Int, te: Int): SpannableStringBuilder {
        val l = list ?: return super.replace(s, e, t, ts, te)
        l.forEach { it.busy++ }; try { super.replace(s, e, t, ts, te) } finally { l.forEach { it.busy-- } }
        return this
    }
    private companion object { val layout = ConcurrentHashMap<Class<*>, Boolean>() }
}
