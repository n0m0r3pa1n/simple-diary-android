package com.nmp90.mysimplediary.markdown

/** Pure text logic shared by both editors. The note is always plain Markdown; nothing else is stored. */
object Markdown {
    enum class Kind { H1, H2, H3, BOLD, ITALIC, STRIKE, QUOTE, BULLET, NUMBER, CHECK_OPEN, CHECK_DONE, PHOTO, MARKER }

    /** [start, end) in the source text. MARKER covers the syntax characters, which are hidden off the active line. */
    data class Span(val kind: Kind, val start: Int, val end: Int)
    data class Edit(val text: String, val selStart: Int, val selEnd: Int = selStart)

    private val HEADING = Regex("^(#{1,3}) ")
    private val CHECK = Regex("^- \\[([ xX])] ")
    private val BULLET = Regex("^[-*] ")
    private val NUMBER = Regex("^(\\d{1,9})\\. ")
    private val PHOTO = Regex("^!\\[([^\\]]*)]\\(([^)]*)\\)$")
    private val PREFIX = Regex("^(#{1,3} |- \\[[ xX]] |[-*] |\\d{1,9}\\. |> )")
    private val INLINE = Regex("(\\*\\*)(?=\\S)(.+?)(?<=\\S)\\*\\*|(~~)(?=\\S)(.+?)(?<=\\S)~~|(\\*)(?=[^\\s*])([^*\\n]*?[^\\s*])\\*(?!\\*)")

    inline fun forEachLine(text: CharSequence, block: (start: Int, end: Int) -> Unit) {
        var s = 0
        while (true) {
            var e = s
            while (e < text.length && text[e] != '\n') e++
            block(s, e)
            if (e >= text.length) return
            s = e + 1
        }
    }

    fun lineStart(t: CharSequence, at: Int): Int { var i = at.coerceIn(0, t.length); while (i > 0 && t[i - 1] != '\n') i--; return i }
    fun lineEnd(t: CharSequence, at: Int): Int { var i = at.coerceIn(0, t.length); while (i < t.length && t[i] != '\n') i++; return i }

    fun lineSpans(text: CharSequence, s: Int, e: Int, out: MutableList<Span>) {
        if (s == e) return
        val line = text.subSequence(s, e).toString()
        PHOTO.find(line)?.let { out += Span(Kind.PHOTO, s, e); return }
        var body = 0
        fun marker(len: Int) { out += Span(Kind.MARKER, s, s + len); body = len }
        val h = HEADING.find(line); val c = CHECK.find(line); val n = NUMBER.find(line)
        when {
            h != null -> { out += Span(Kind.entries[h.groupValues[1].length - 1], s, e); marker(h.value.length) }
            c != null -> { out += Span(if (c.groupValues[1] == " ") Kind.CHECK_OPEN else Kind.CHECK_DONE, s, e); body = c.value.length }
            BULLET.containsMatchIn(line) -> { out += Span(Kind.BULLET, s, e); body = 2 }
            n != null -> { out += Span(Kind.NUMBER, s, e); body = n.value.length }
            line.startsWith("> ") -> { out += Span(Kind.QUOTE, s, e); marker(2) }
        }
        inline(line, s, body, line.length, out)
    }

    private fun inline(line: String, base: Int, from: Int, to: Int, out: MutableList<Span>) {
        var at = from
        while (at < to) {
            val m = INLINE.find(line, at) ?: return
            if (m.range.last >= to) return
            val mark = m.groupValues[1].ifEmpty { m.groupValues[3].ifEmpty { m.groupValues[5] } }
            val kind = when (mark) { "**" -> Kind.BOLD; "~~" -> Kind.STRIKE; else -> Kind.ITALIC }
            val a = m.range.first; val b = m.range.last + 1
            out += Span(Kind.MARKER, base + a, base + a + mark.length)
            out += Span(kind, base + a + mark.length, base + b - mark.length)
            inline(line, base, a + mark.length, b - mark.length, out)
            out += Span(Kind.MARKER, base + b - mark.length, base + b)
            at = b
        }
    }

    fun spans(text: CharSequence): List<Span> = ArrayList<Span>().also { o -> forEachLine(text) { s, e -> lineSpans(text, s, e, o) } }

    /** Puts [prefix] on the current line, swaps another one for it, or takes it off. The cursor stays in its word. */
    fun togglePrefix(text: CharSequence, selStart: Int, selEnd: Int, prefix: String): Edit {
        val s = lineStart(text, selStart); val e = lineEnd(text, s)
        val line = text.subSequence(s, e).toString(); val old = PREFIX.find(line)?.value ?: ""
        val new = if (old == prefix) "" else prefix; val d = new.length - old.length
        fun move(i: Int) = if (i <= s + old.length) s + new.length else i + d
        return Edit(text.substring(0, s) + new + line.substring(old.length) + text.substring(e), move(selStart), move(selEnd).coerceAtLeast(move(selStart)))
    }

    /** Wraps the selection, or the word under the cursor, or opens an empty pair. A second call takes the marks off. */
    fun toggleWrap(text: CharSequence, selStart: Int, selEnd: Int, mark: String): Edit {
        var a = selStart; var b = selEnd
        if (a == b) { while (a > 0 && text[a - 1].isLetterOrDigit()) a--; while (b < text.length && text[b].isLetterOrDigit()) b++ }
        val m = mark.length
        val has = a >= m && b + m <= text.length && text.substring(a - m, a) == mark && text.substring(b, b + m) == mark &&
            !(mark == "*" && a >= 2 && text[a - 2] == '*' && !(a >= 3 && text[a - 3] == '*'))
        return if (has) Edit(text.substring(0, a - m) + text.substring(a, b) + text.substring(b + m), selStart - m, selEnd - m)
        else Edit(text.substring(0, a) + mark + text.substring(a, b) + mark + text.substring(b), selStart + m, selEnd + m)
    }

    /** What a new line should start with, given the line that was just split. Null: leave it alone. "" : end the list. */
    fun continuation(line: String): String? {
        val c = CHECK.find(line)?.value; val b = BULLET.find(line)?.value; val n = NUMBER.find(line); val q = if (line.startsWith("> ")) "> " else null
        val p = c ?: b ?: n?.value ?: q ?: return null
        if (line == p) return ""
        return when { c != null -> "- [ ] "; n != null -> "${n.groupValues[1].toLong() + 1}. "; else -> p }
    }

    /** Called after a single '\n' was inserted at [at]. Returns the follow-up edit, or null. */
    fun afterNewline(text: CharSequence, at: Int): Edit? {
        val s = lineStart(text, at); val line = text.subSequence(s, at).toString()
        val c = continuation(line) ?: return null
        return if (c.isEmpty()) Edit(text.substring(0, s) + text.substring(at + 1), s) else Edit(text.substring(0, at + 1) + c + text.substring(at + 1), at + 1 + c.length)
    }

    fun toggleCheck(text: CharSequence, at: Int): String? {
        val s = lineStart(text, at); val m = CHECK.find(text.subSequence(s, lineEnd(text, s)).toString()) ?: return null
        return text.substring(0, s + 3) + (if (m.groupValues[1] == " ") "x" else " ") + text.substring(s + 4)
    }

    /** A photo is a paragraph of its own, with empty lines around it so other Markdown readers agree. */
    fun insertPhoto(text: CharSequence, at: Int, id: String, caption: String = ""): Edit {
        val e = lineEnd(text, at); val before = text.substring(0, e).trimEnd('\n'); val after = text.substring(e).trimStart('\n')
        val head = (if (before.isEmpty()) "" else "$before\n\n") + "![$caption](photo:$id)\n\n"
        return Edit(head + after, head.length)
    }

    fun CharSequence.substring(a: Int, b: Int = length) = subSequence(a, b).toString()

    /** The words without any marks, for lists and search results. Photos are left out. */
    fun plain(text: CharSequence): String {
        val out = StringBuilder()
        forEachLine(text) { s, e ->
            val spans = ArrayList<Span>().also { lineSpans(text, s, e, it) }
            if (spans.none { it.kind == Kind.PHOTO }) {
                val line = StringBuilder(text.subSequence(s, e))
                for (m in spans.filter { it.kind == Kind.MARKER }.sortedByDescending { it.start }) line.delete(m.start - s, m.end - s)
                if (spans.any { it.kind == Kind.BULLET || it.kind == Kind.CHECK_OPEN || it.kind == Kind.CHECK_DONE }) PREFIX.find(line)?.let { line.delete(0, it.value.length) }
                if (line.isNotBlank()) { if (out.isNotEmpty()) out.append('\n'); out.append(line.trim()) }
            }
        }
        return out.toString()
    }

    /** The heading an entry begins with, if it begins with one. */
    fun title(text: CharSequence): String? {
        val first = text.lineSequence().firstOrNull { it.isNotBlank() } ?: return null
        return if (first.startsWith("# ")) plain(first).ifBlank { null } else null
    }

    /** What is left of an entry under its title. */
    fun body(text: String): String = if (title(text) == null) text else text.trimStart().substringAfter('\n', "")

    data class Checklist(val done: Int, val total: Int, val next: String?)

    /** How far a list of boxes has come, or null when there are no boxes. */
    fun checklist(text: CharSequence): Checklist? {
        var done = 0; var total = 0; var next: String? = null
        forEachLine(text) { s, e -> CHECK.find(text.subSequence(s, e))?.let { total++; if (it.groupValues[1] == " ") { if (next == null) next = plain(text.subSequence(s, e)) } else done++ } }
        return if (total == 0) null else Checklist(done, total, next)
    }
}
