package com.nmp90.mysimplediary.yourdata.impl.domain

import com.nmp90.mysimplediary.base.Outcome
import kotlinx.datetime.LocalDate

/** Which days go into the book, with the words for the cover. [photos] and [tracked] can be left out. */
data class BookPlan(val from: LocalDate, val to: LocalDate, val title: String, val photos: Boolean = true, val tracked: Boolean = true)

/** Lays the diary out on pages and makes a PDF of it, on the phone. */
interface Bookbinder {
    suspend fun pages(plan: BookPlan): Int
    /** [progress] goes from 0 to 1. When it is stopped or fails, no half of a book is left. */
    suspend fun bind(plan: BookPlan, address: String, progress: (Float) -> Unit): Outcome<Unit>
}

/**
 * Divides what stands one under another into pages. A piece with several [lines] may be cut between them; the rest must stay whole.
 * [keep] pieces, such as a heading, never stand alone at the bottom of a page.
 */
class Piece(val lines: List<Float>, val keep: Boolean = false, val before: Float = 0f, val newPage: Boolean = false) { val height: Float get() = lines.sum() }

/** Lines from [first] until [end] of the piece [piece], standing at [top]. */
data class Placed(val piece: Int, val first: Int, val end: Int, val top: Float)

object Pages {
    /** A single line of a paragraph does not travel alone, when it can be helped. */
    private const val TOGETHER = 2

    fun divide(pieces: List<Piece>, height: Float): List<List<Placed>> {
        val pages = ArrayList<MutableList<Placed>>(); var y = 0f; pages += ArrayList<Placed>()
        fun turn() { pages += ArrayList<Placed>(); y = 0f }
        for ((i, p) in pieces.withIndex()) {
            if (p.newPage && pages.last().isNotEmpty()) turn()
            if (p.lines.isEmpty()) continue
            var gap = if (pages.last().isEmpty()) 0f else p.before
            // A heading looks ahead: there must be room for the beginning of what follows it.
            if (p.keep) { var need = gap + p.height; var j = i + 1; while (j < pieces.size && pieces[j].keep && !pieces[j].newPage) { need += pieces[j].before + pieces[j].height; j++ }; pieces.getOrNull(j)?.takeIf { !it.newPage }?.let { need += it.before + it.lines.take(TOGETHER).sum() }; if (pages.last().isNotEmpty() && y + need > height) { turn(); gap = 0f } }
            var first = 0
            while (first < p.lines.size) {
                var end = first; var h = 0f; while (end < p.lines.size && y + gap + h + p.lines[end] <= height) { h += p.lines[end]; end++ }
                val left = p.lines.size - end
                // Neither the first line of a paragraph below, nor its last above.
                if (left > 0 && end - first < TOGETHER && first == 0 && pages.last().isNotEmpty()) { turn(); gap = 0f; continue }
                if (left in 1 until TOGETHER && end - first > TOGETHER) { end--; h -= p.lines[end] }
                // Taller than a whole page, as a photo might be: it takes one for itself.
                if (end == first) { if (pages.last().isNotEmpty()) { turn(); gap = 0f; continue }; end = first + 1; h = p.lines[first] }
                pages.last() += Placed(i, first, end, y + gap); y += gap + h; first = end; if (first < p.lines.size) { turn(); gap = 0f }
            }
        }
        if (pages.last().isEmpty()) pages.removeAt(pages.lastIndex); return pages
    }
}
