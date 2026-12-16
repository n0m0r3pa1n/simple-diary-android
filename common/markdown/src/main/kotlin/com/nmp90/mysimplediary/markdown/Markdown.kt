package com.nmp90.mysimplediary.markdown

/** The text of an entry. It is always plain Markdown and nothing else is stored; this finds what is in it and changes it. */
object Markdown {
    enum class Kind { H1, H2, H3, BOLD, ITALIC, STRIKE, LINK, QUOTE, BULLET, NUMBER, CHECK_OPEN, CHECK_DONE, PHOTO, TABLE, MARKER }

    /** [start, end) in the source text. MARKER covers the signs, which are hidden except on the line being written. */
    data class Span(val kind: Kind, val start: Int, val end: Int)
    data class Edit(val text: String, val selStart: Int, val selEnd: Int = selStart)

    /** What a whole line can be. */
    enum class Block { Bullet, Check, Heading, Number, Quote }
    /** What words can be. */
    enum class Mark(internal val sign: String, internal val kind: Kind) { Bold("**", Kind.BOLD), Italic("*", Kind.ITALIC) }

    private val HEADING = Regex("^(#{1,3}) ")
    private val CHECK = Regex("^- \\[([ xX])] ")
    private val BULLET = Regex("^[-*] ")
    private val NUMBER = Regex("^(\\d{1,9})\\. ")
    private val PHOTO = Regex("^!\\[([^\\]]*)]\\(photo:([^)]*)\\)$")
    private val TABLE = Regex("^\\s*\\|.*\\|\\s*$")
    private val PREFIX = Regex("^(#{1,3} |- \\[[ xX]] |[-*] |\\d{1,9}\\. |> )")
    // An underscore counts only around whole words, so that ^_^ and #long_walk stay as they are.
    private const val BEFORE = "(?<![^\\s(\"'„“«*~\\[])"
    private const val AFTER = "(?![^\\s.,!?;:)\"'“”»…*~\\]])"
    private val INLINE = Regex("(\\*\\*)(?=\\S).+?(?<=\\S)\\*\\*(?!\\*)|(~~)(?=\\S).+?(?<=\\S)~~|(\\*)(?=[^\\s*])[^*\\n]*?[^\\s*]\\*(?!\\*)|$BEFORE(__)(?=\\S).+?(?<=\\S)__$AFTER|$BEFORE(_)(?=[^\\s_])[^_\\n]*?[^\\s_]_$AFTER|!?\\[([^\\]\\n]+)]\\((?:https?://|mailto:)[^\\s)]+\\)|https?://[^\\s<>()]+")
    private val INLINE_KINDS = listOf(Kind.BOLD, Kind.STRIKE, Kind.ITALIC, Kind.BOLD, Kind.ITALIC)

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
        if (PHOTO.containsMatchIn(line)) { out += Span(Kind.PHOTO, s, e); return }
        if (TABLE.containsMatchIn(line)) { out += Span(Kind.TABLE, s, e); return }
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
            // Nothing after [to] is looked at: the signs that close the outer words are not part of the inner ones.
            val m = INLINE.find(if (to == line.length) line else line.substring(0, to), at) ?: return
            val a = m.range.first; val b = m.range.last + 1; val which = (1..5).firstOrNull { m.groupValues[it].isNotEmpty() }
            if (which != null) {
                val sign = m.groupValues[which].length
                out += Span(Kind.MARKER, base + a, base + a + sign); out += Span(INLINE_KINDS[which - 1], base + a + sign, base + b - sign)
                inline(line, base, a + sign, b - sign, out)
                out += Span(Kind.MARKER, base + b - sign, base + b)
            } else if (m.groupValues[6].isNotEmpty()) {
                val words = line.indexOf('[', a) + 1; val end = words + m.groupValues[6].length
                out += Span(Kind.MARKER, base + a, base + words); out += Span(Kind.LINK, base + words, base + end); out += Span(Kind.MARKER, base + end, base + b)
            } else out += Span(Kind.LINK, base + a, base + a + m.value.trimEnd('.', ',', '!', '?', ';', ':', '"', '\'').length)
            at = b
        }
    }

    fun spans(text: CharSequence): List<Span> = ArrayList<Span>().also { o -> forEachLine(text) { s, e -> lineSpans(text, s, e, o) } }

    /** Where a LINK leads: written after its words, or the words themselves. */
    fun address(text: CharSequence, link: Span): String = if (text.startsWith("](", link.end)) text.substring(link.end + 2, text.indexOf(')', link.end)) else text.substring(link.start, link.end)
    private fun CharSequence.startsWith(s: String, at: Int) = at >= 0 && at + s.length <= length && substring(at, at + s.length) == s

    /** The id and the words under a photo, when the line is one. */
    fun photo(line: CharSequence): Pair<String, String>? = PHOTO.find(line)?.run { groupValues[2] to groupValues[1] }
    /** How many signs a list line begins with. */
    fun prefixLength(line: CharSequence): Int = PREFIX.find(line)?.value?.length ?: 0

    private fun blockOf(line: CharSequence): Block? = when { CHECK.containsMatchIn(line) -> Block.Check; BULLET.containsMatchIn(line) -> Block.Bullet; NUMBER.containsMatchIn(line) -> Block.Number; HEADING.containsMatchIn(line) -> Block.Heading; line.startsWith("> ") -> Block.Quote; else -> null }

    data class Shape(val block: Block? = null, val marks: Set<Mark> = emptySet())

    /** What the buttons should show as pressed. */
    fun shape(text: CharSequence, selStart: Int, selEnd: Int): Shape {
        val s = lineStart(text, selStart); val e = lineEnd(text, s)
        return Shape(blockOf(text.subSequence(s, e)), Mark.entries.filterTo(LinkedHashSet()) { m -> marked(text, s, e, m).any { it.start <= selStart && it.end >= minOf(selEnd, e) } })
    }
    private fun marked(text: CharSequence, s: Int, e: Int, mark: Mark) = ArrayList<Span>().also { lineSpans(text, s, e, it) }.filter { it.kind == mark.kind }

    /** Makes every chosen line a [block], or plain again when all of them are already. The cursor stays in its word. */
    fun toggle(text: CharSequence, selStart: Int, selEnd: Int, block: Block): Edit {
        val first = lineStart(text, selStart); val last = lineEnd(text, if (selEnd > selStart && selEnd == lineStart(text, selEnd)) selEnd - 1 else selEnd)
        val lines = text.substring(first, last).split('\n'); val many = lines.size > 1
        val off = lines.filter { !many || it.isNotBlank() }.let { some -> some.isNotEmpty() && some.all { blockOf(it) == block } }
        var number = if (block == Block.Number && first > 0) NUMBER.find(text.substring(lineStart(text, first - 1), first - 1))?.run { groupValues[1].toLong() } ?: 0 else 0
        val out = StringBuilder(text.substring(0, first)); var a = selStart; var b = selEnd; var at = first
        lines.forEachIndexed { i, line ->
            val old = PREFIX.find(line)?.value ?: ""
            val new = when {
                many && line.isBlank() -> old
                off -> ""
                else -> when (block) { Block.Bullet -> "- "; Block.Check -> "- [ ] "; Block.Quote -> "> "; Block.Number -> "${++number}. "; Block.Heading -> if (i == 0 && text.substring(0, first).isBlank()) "# " else "## " }
            }
            val begin = out.length
            fun move(p: Int) = if (p - at <= old.length) begin + new.length else begin + new.length + p - at - old.length
            if (selStart in at..at + line.length) a = move(selStart)
            if (selEnd in at..at + line.length) b = move(selEnd)
            out.append(new).append(line, old.length, line.length); if (i < lines.lastIndex) out.append('\n')
            at += line.length + 1
        }
        if (selEnd > last) b = out.length + selEnd - last
        return Edit(out.append(text.substring(last)).toString(), a, b.coerceAtLeast(a))
    }

    private class Change(val at: Int, val remove: Int, val put: String, val closing: Boolean = false)

    /**
     * Marks the chosen words, or the word under the cursor, or opens an empty pair of signs. Inside words that have the mark it takes it off.
     * At their end it only steps out, as everywhere else when the person has written the bold words and goes on; once more takes the mark off.
     */
    fun toggle(text: CharSequence, selStart: Int, selEnd: Int, mark: Mark): Edit {
        val sign = mark.sign; val m = sign.length
        // An empty pair around the cursor is closed again.
        if (selStart == selEnd && text.startsWith(sign, selStart - m) && text.startsWith(sign, selStart) && !text.startsWith("*", selStart - m - 1) && !text.startsWith("*", selStart + m)) return Edit(text.substring(0, selStart - m) + text.substring(selStart + m), selStart - m)
        if (selStart == selEnd) stepOut(text, selStart, mark)?.let { return it }
        val changes = ArrayList<Change>(); val wrap = ArrayList<Pair<Int, Int>>(); val drop = LinkedHashSet<Span>(); var all = true
        var s = lineStart(text, selStart)
        while (true) {
            val e = lineEnd(text, s); val body = s + prefixLength(text.subSequence(s, e))
            var a = maxOf(selStart, body); var b = minOf(selEnd, e); val here = marked(text, s, e, mark)
            if (selStart == selEnd) {
                a = maxOf(selStart, body).coerceAtMost(e); b = a; val around = here.firstOrNull { a in it.start..it.end + m }
                if (around != null) { a = around.start; b = around.end } else { while (a > body && text[a - 1].isLetterOrDigit()) a--; while (b < e && text[b].isLetterOrDigit()) b++ }
            } else { while (a < b && text[a].isWhitespace()) a++; while (b > a && text[b - 1].isWhitespace()) b-- }
            if (a < b || selStart == selEnd) {
                val touched = here.filter { it.start <= b && it.end >= a }
                if (touched.none { it.start - m <= a && it.end + m >= b }) all = false
                drop += touched; wrap += minOf(a, touched.minOfOrNull { it.start - m } ?: a) to maxOf(b, touched.maxOfOrNull { it.end + m } ?: b)
            }
            if (e >= selEnd) break else s = e + 1
        }
        for (d in drop) { changes += Change(d.start - m, m, ""); changes += Change(d.end, m, "") }
        if (wrap.isNotEmpty() && !all) for ((a, b) in wrap) { changes += Change(a, 0, sign); changes += Change(b, 0, sign, closing = true) }
        return change(text, changes, selStart, selEnd)
    }

    private fun stepOut(text: CharSequence, at: Int, mark: Mark): Edit? {
        val s = lineStart(text, at); val e = lineEnd(text, at); val m = mark.sign.length
        if (marked(text, s, e, mark).any { it.end == at }) return Edit(text.toString(), at + m)
        // "**word |**": a sign after a space closes nothing, so the space goes out together with the cursor.
        if (at == s || text[at - 1] != ' ' || !text.startsWith(mark.sign, at)) return null
        val words = text.substring(s, at); val open = words.lastIndexOf(mark.sign); val inside = if (open < 0) "" else words.substring(open + m)
        return if (inside.isBlank() || inside.startsWith(' ')) null else Edit(text.substring(0, s + open + m) + inside.trimEnd() + mark.sign + inside.takeLastWhile { it == ' ' } + text.substring(at + m), at + m)
    }

    private fun change(text: CharSequence, changes: List<Change>, selStart: Int, selEnd: Int): Edit {
        val sorted = changes.sortedWith(compareBy({ it.at }, { !it.closing && it.remove == 0 })); val out = StringBuilder(); var from = 0
        for (c in sorted) { out.append(text, from, maxOf(from, c.at)).append(c.put); from = maxOf(from, c.at + c.remove) }
        out.append(text, from, text.length)
        fun move(p: Int) = p + sorted.sumOf { c -> if (c.remove > 0) -(p - c.at).coerceIn(0, c.remove) else if (p > c.at || (p == c.at && !c.closing)) c.put.length else 0 }
        return Edit(out.toString(), move(selStart), move(selEnd).coerceAtLeast(move(selStart)))
    }

    /** Called after a single '\n' was inserted at [at]: a list goes on, and an empty line of a list ends it. Null when nothing follows. */
    fun afterNewline(text: CharSequence, at: Int): Edit? {
        val s = lineStart(text, at); val line = text.substring(s, at)
        val check = CHECK.find(line)?.value; val bullet = BULLET.find(line)?.value; val number = NUMBER.find(line); val quote = if (line.startsWith("> ")) "> " else null
        val prefix = check ?: bullet ?: number?.value ?: quote ?: return null
        if (line == prefix) return Edit(text.substring(0, s) + text.substring(at + 1), s)
        val next = when { check != null -> "- [ ] "; number != null -> "${number.groupValues[1].toLong() + 1}. "; else -> prefix }
        val rest = text.substring(at + 1)
        return Edit(text.substring(0, at + 1) + next + (if (number == null) rest else counted(rest, number.groupValues[1].toLong() + 1)), at + 1 + next.length)
    }

    /** The lines after a new one in a numbered list each go one further. */
    private fun counted(rest: String, taken: Long): String {
        val lines = rest.split('\n').toMutableList(); var n = taken
        for (i in 1..lines.lastIndex) { val m = NUMBER.find(lines[i]) ?: break; if (m.groupValues[1].toLong() != n) break; n++; lines[i] = "$n. " + lines[i].substring(m.value.length) }
        return lines.joinToString("\n")
    }

    fun toggleCheck(text: CharSequence, at: Int): String? {
        val s = lineStart(text, at); val m = CHECK.find(text.subSequence(s, lineEnd(text, s))) ?: return null
        return text.substring(0, s + 3) + (if (m.groupValues[1] == " ") "x" else " ") + text.substring(s + 4)
    }

    private val PHOTO_INSIDE = Regex("!\\[[^\\]\\n]*]\\(photo:[^)\\n]*\\)")
    /** Puts a line break between a photo and words typed right beside it, around [at]. Null when there is nothing to part. */
    fun apart(text: CharSequence, at: Int): Edit? {
        val s = lineStart(text, at); val line = text.substring(s, lineEnd(text, at)); val m = PHOTO_INSIDE.find(line) ?: return null
        if (m.value.length == line.length) return null
        val before = line.substring(0, m.range.first); val after = line.substring(m.range.last + 1); val cursor = at - s
        val first = if (before.isEmpty()) "" else "$before\n"; val last = if (after.isEmpty()) "" else "\n$after"
        return Edit(text.substring(0, s) + first + m.value + last + text.substring(s + line.length), s + cursor + (if (cursor > m.range.first && before.isNotEmpty()) 1 else 0) + (if (cursor > m.range.last + 1) 1 else 0))
    }
    /** Other words under the photo of the line at [at]. What would break the line is left out. */
    fun caption(text: CharSequence, at: Int, words: String): String? { val s = lineStart(text, at); val e = lineEnd(text, at); val (id, _) = photo(text.subSequence(s, e)) ?: return null; return text.substring(0, s) + "![${words.replace(Regex("[\\[\\]\\n]"), " ").trim()}](photo:$id)" + text.substring(e) }
    /** Takes away the photo at [at], with one of the empty lines around it. */
    fun withoutPhoto(text: CharSequence, at: Int): Edit? {
        val s = lineStart(text, at); val e = lineEnd(text, at); if (photo(text.subSequence(s, e)) == null) return null
        val before = text.substring(0, s).trimEnd('\n'); val after = text.substring(e).trimStart('\n')
        return Edit(before + (if (before.isEmpty() || after.isEmpty()) "" else "\n\n") + after, before.length)
    }
    fun photos(text: CharSequence): Int { var n = 0; forEachLine(text) { s, e -> if (PHOTO.containsMatchIn(text.subSequence(s, e))) n++ }; return n }

    /** A photo is a paragraph of its own, with empty lines around it so other Markdown readers agree. */
    fun insertPhoto(text: CharSequence, at: Int, id: String, caption: String = ""): Edit {
        val e = lineEnd(text, at); val before = text.substring(0, e).trimEnd('\n'); val after = text.substring(e).trimStart('\n')
        val head = (if (before.isEmpty()) "" else "$before\n\n") + "![$caption](photo:$id)\n\n"
        return Edit(head + after, head.length)
    }

    private fun CharSequence.substring(a: Int, b: Int = length) = subSequence(a, b).toString()

    /** The words without any marks, for lists and search results. Photos are left out. */
    fun plain(text: CharSequence): String {
        val out = StringBuilder()
        forEachLine(text) { s, e ->
            val spans = ArrayList<Span>().also { lineSpans(text, s, e, it) }
            if (spans.none { it.kind == Kind.PHOTO }) {
                val line = bare(text, s, e, spans)
                if (spans.any { it.kind == Kind.BULLET || it.kind == Kind.CHECK_OPEN || it.kind == Kind.CHECK_DONE }) line.delete(0, prefixLength(line))
                if (line.isNotBlank()) { if (out.isNotEmpty()) out.append('\n'); out.append(line.trim()) }
            }
        }
        return out.toString()
    }
    private fun bare(text: CharSequence, s: Int, e: Int, spans: List<Span>) = StringBuilder(text.subSequence(s, e)).apply { for (m in spans.filter { it.kind == Kind.MARKER }.sortedByDescending { it.start }) delete(m.start - s, m.end - s) }

    /** The entry for someone who knows nothing of Markdown: in a message, for example. Lists stay lists and links keep their addresses. */
    fun readable(text: CharSequence): String {
        val out = ArrayList<String>()
        forEachLine(text) { s, e ->
            val spans = ArrayList<Span>().also { lineSpans(text, s, e, it) }; val photo = photo(text.subSequence(s, e))
            if (photo != null) { if (photo.second.isNotBlank()) out += photo.second } else {
                val line = bare(text, s, e, spans)
                val sign = when (spans.firstOrNull()?.kind) { Kind.BULLET -> "• "; Kind.CHECK_OPEN -> "☐ "; Kind.CHECK_DONE -> "☑ "; else -> null }
                if (sign != null) line.replace(0, prefixLength(line), sign)
                for (l in spans) if (l.kind == Kind.LINK && l.end < e && text[l.end] == ']') address(text, l).let { a -> val words = text.substring(l.start, l.end); line.indexOf(words).let { if (it >= 0) line.insert(it + words.length, " ($a)") } }
                out += line.toString().trimEnd()
            }
        }
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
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
