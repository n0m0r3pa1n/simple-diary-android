package com.nmp90.mysimplediary.editor.impl.domain

/** What an older text has that the one of today does not. */
internal object Difference {
    private val WORD = Regex("\\S+")
    private const val MOST = 3_000

    /** Places in [old] of the words that are missing from [now], each run of them in one piece. */
    fun missing(old: String, now: String): List<IntRange> {
        val a = WORD.findAll(old).toList(); val b = WORD.findAll(now).map { it.value }.toList()
        var from = 0; while (from < a.size && from < b.size && a[from].value == b[from]) from++
        var ea = a.size; var eb = b.size; while (ea > from && eb > from && a[ea - 1].value == b[eb - 1]) { ea--; eb-- }
        val n = ea - from; val m = eb - from; val kept = BooleanArray(a.size) { it < from || it >= ea }
        if (n > 0 && m > 0 && n <= MOST && m <= MOST) {
            // The longest run of words that both have, in the same order.
            val best = Array(n + 1) { ShortArray(m + 1) }
            for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) best[i][j] = if (a[from + i].value == b[from + j]) (best[i + 1][j + 1] + 1).toShort() else maxOf(best[i + 1][j], best[i][j + 1])
            var i = 0; var j = 0; while (i < n && j < m) if (a[from + i].value == b[from + j]) { kept[from + i] = true; i++; j++ } else if (best[i + 1][j] >= best[i][j + 1]) i++ else j++
        } else if (n > MOST || m > MOST) { val there = b.toHashSet(); for (i in from until ea) kept[i] = a[i].value in there }
        val out = ArrayList<IntRange>(); var last = -2
        for (i in a.indices) if (!kept[i]) { if (i == last + 1) out[out.lastIndex] = out.last().first..a[i].range.last else out += a[i].range; last = i }
        return out
    }
    fun words(text: String): Int = WORD.findAll(text).count()
}
