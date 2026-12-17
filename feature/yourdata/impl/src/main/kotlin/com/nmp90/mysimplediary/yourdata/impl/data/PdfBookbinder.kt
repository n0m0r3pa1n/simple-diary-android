package com.nmp90.mysimplediary.yourdata.impl.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.provider.DocumentsContract
import android.system.ErrnoException
import android.system.OsConstants
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.core.net.toUri
import com.nmp90.mysimplediary.appearance.api.domain.House
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.art.faceBitmap
import com.nmp90.mysimplediary.art.houseBitmap
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.markdown.Markdown.Kind
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.notes.api.domain.WholeDiary
import com.nmp90.mysimplediary.photos.api.domain.Photos
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.ui.Moods
import com.nmp90.mysimplediary.ui.OnMood
import com.nmp90.mysimplediary.ui.text
import com.nmp90.mysimplediary.yourdata.impl.R
import com.nmp90.mysimplediary.yourdata.impl.domain.BookPlan
import com.nmp90.mysimplediary.yourdata.impl.domain.Bookbinder
import com.nmp90.mysimplediary.yourdata.impl.domain.Pages
import com.nmp90.mysimplediary.yourdata.impl.domain.Piece
import com.nmp90.mysimplediary.yourdata.impl.domain.Placed
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.coroutineContext

/** A5, as small books are. In points; everything is laid out [FINE] times larger, because Android measures letters in whole points. */
private const val WIDTH = 420; private const val HEIGHT = 595; private const val FINE = 4f
private const val SIDE = 46f; private const val TOP = 50f; private const val FOOT = 54f; private const val COLUMN = WIDTH - 2 * SIDE; private const val TALL = HEIGHT - TOP - FOOT
private const val LETTERS = 10.5f; private const val PHOTO = 230f

@Inject @ContributesBinding(AppScope::class)
class PdfBookbinder(private val context: Context, private val diary: WholeDiary, private val photos: Photos, private val trackers: Trackers, private val house: House, private val dispatchers: DiaryDispatchers) : Bookbinder {
    private val locale: Locale get() = context.resources.configuration.locales[0]
    private val ink = OnMood.first.toArgb(); private val quiet = lerp(OnMood.first, Color.White, .35f).toArgb()

    /** Something on a page. [draw] gets the canvas in points with the piece's first visible line at the top. */
    private class Part(val piece: Piece, val paper: Int? = null, val heavy: Boolean = false, val draw: (Canvas, Placed) -> Unit)
    private class Laid(val parts: List<Part>, val pages: List<List<Placed>>)

    override suspend fun pages(plan: BookPlan): Int = withContext(dispatchers.work) { lay(plan).pages.size + 1 }

    override suspend fun bind(plan: BookPlan, address: String, progress: (Float) -> Unit): Outcome<Unit> = withContext(dispatchers.io) {
        try {
            val book = lay(plan); progress(.1f); val total = book.pages.size + 1
            val stream = context.contentResolver.openOutputStream(address.toUri(), "wt") ?: throw IOException("nothing at the address")
            stream.buffered().use { out -> val joiner = PdfJoiner(out); var at = 0
                joiner.add(part { page(it, 1) { c -> cover(c, plan) } })
                while (at < book.pages.size) {
                    // As many pages at a time as there are few photos on them.
                    var end = at; var heavy = 0; while (end < book.pages.size && end - at < 40) { heavy += book.pages[end].count { book.parts[it.piece].heavy }; if (heavy > 8 && end > at) break; end++ }
                    val from = at; joiner.add(part { pdf -> for (i in from until end) page(pdf, i + 2) { c -> print(c, book, i) } }); at = end; coroutineContext.ensureActive(); progress(.1f + .9f * (at + 1) / total)
                }
                joiner.finish()
            }
            progress(1f); Outcome.Done(Unit)
        } catch (e: CancellationException) { forget(address); throw e } catch (e: IOException) {
            forget(address); Outcome.Failed(if (generateSequence<Throwable>(e) { it.cause }.any { it is ErrnoException && it.errno == OsConstants.ENOSPC }) Outcome.Reason.NoSpace else Outcome.Reason.NotAllowed)
        } catch (_: SecurityException) { Outcome.Failed(Outcome.Reason.NotAllowed) }
    }
    private fun forget(address: String) { runCatching { DocumentsContract.deleteDocument(context.contentResolver, address.toUri()) } }
    private inline fun part(fill: (PdfDocument) -> Unit): ByteArray { val pdf = PdfDocument(); try { fill(pdf); return ByteArrayOutputStream().also(pdf::writeTo).toByteArray() } finally { pdf.close() } }
    private inline fun page(pdf: PdfDocument, number: Int, draw: (Canvas) -> Unit) { val p = pdf.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, number).create()); draw(p.canvas); pdf.finishPage(p) }

    // ----- what stands on the pages
    private val families = createFontFamilyResolver(context)
    private fun face(family: FontFamily, bold: Boolean): Typeface = families.resolve(family, if (bold) FontWeight.Bold else FontWeight.Normal).value as Typeface
    private fun pen(size: Float, font: EntryFont = EntryFont.Friendly, bold: Boolean = false, color: Int = ink) = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = face(font.family, bold); textSize = size * font.scale * FINE; this.color = color }
    private fun set(text: CharSequence, pen: TextPaint, spacing: Float = 1.2f, width: Float = COLUMN): StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, pen, (width * FINE).toInt()).setLineSpacing(0f, spacing).setIncludePad(false).build()
    private fun written(l: StaticLayout, keep: Boolean = false, before: Float = 0f, newPage: Boolean = false, paper: Int? = null) = Part(Piece((0 until l.lineCount).map { (l.getLineBottom(it) - l.getLineTop(it)) / FINE }, keep, before, newPage), paper) { c, p ->
        c.save(); c.scale(1 / FINE, 1 / FINE); val top = l.getLineTop(p.first).toFloat(); c.clipRect(-SIDE * FINE, 0f, l.width + SIDE * FINE, l.getLineBottom(p.end - 1) - top); c.translate(0f, -top); l.draw(c); c.restore()
    }

    private suspend fun lay(plan: BookPlan): Laid {
        val all = diary.entries().filter { it.day in plan.from..plan.to }; val who = trackers.all.first(); val parts = ArrayList<Part>()
        val month = DateTimeFormatter.ofPattern("LLLL yyyy", locale); val day = DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)
        for ((first, inMonth) in all.groupBy { LocalDate(it.day.year, it.day.month, 1) }) {
            coroutineContext.ensureActive(); parts += written(set(first.toJavaLocalDate().format(month).replaceFirstChar { it.titlecase(locale) }, pen(24f, bold = true)), keep = true, newPage = true)
            if (plan.tracked) faces(inMonth, who)?.let { parts += it }
            for ((d, entries) in inMonth.groupBy { it.day }) { parts += written(set(d.toJavaLocalDate().format(day).replaceFirstChar { it.titlecase(locale) }, pen(13f, bold = true)), keep = true, before = 20f)
                // Faces without words stand together in one line under the day, instead of a line each.
                val (bare, told) = entries.partition { it.text.isBlank() }; val marks = bare.mapNotNull { shown(it, who) }; if (marks.isNotEmpty()) parts += written(set(marks.joinToString("  ·  "), pen(8.5f, color = quiet)), keep = told.isNotEmpty(), before = 6f)
                for (n in told) parts += entry(n, who, plan.photos) }
        }
        return Laid(parts, Pages.divide(parts.map { it.piece }, TALL))
    }

    private fun shown(n: Note, who: List<Tracker>) = n.track?.let { t -> who.firstOrNull { it.id == t.tracker }?.let { "${it.name.text(context)}: ${context.getString(Level.of(t.level)!!.title).lowercase(locale)}" } }

    private fun entry(n: Note, who: List<Tracker>, withPhotos: Boolean): List<Part> {
        val font = EntryFont.of(n.font)
        // For print every backdrop becomes a light paper: a dark page drinks ink, and words on it are hard to read.
        val paper = Backdrop.of(n.background)?.let { b -> lerp(b.paper, Color.White, if (b.dark) .82f else .25f).toArgb() }; val out = ArrayList<Part>()
        val head = listOfNotNull(n.time?.let { "%02d:%02d".format(Locale.ROOT, it.hour, it.minute) }, shown(n, who), n.tags.filter { it !in n.text }.joinToString(" ").ifEmpty { null }).joinToString("  ·  "); if (head.isNotEmpty()) out += written(set(head, pen(8.5f, color = quiet)), keep = true, before = 10f, paper = paper)
        val lines = n.text.trim('\n').split('\n'); var from = 0
        fun flush(to: Int) { val block = lines.subList(from, to).joinToString("\n").trim('\n'); if (block.isNotBlank()) out += written(set(dress(block, font), pen(LETTERS, font), 1.32f), before = if (out.isEmpty()) 10f else 4f, paper = paper) }
        for ((i, line) in lines.withIndex()) { val (id, words) = Markdown.photo(line) ?: continue; flush(i); from = i + 1; if (withPhotos) photos.path(id)?.let { photo(it, paper) }?.let { out += it; if (words.isNotBlank()) out += written(set(words, pen(8.5f, color = quiet)), before = 3f, paper = paper) } }
        flush(lines.size); return out
    }

    /** The text without its signs, in the letters of the entry. */
    private fun dress(text: String, font: EntryFont): CharSequence {
        val out = SpannableStringBuilder(); val bold = face(font.family, true); val indent = (15 * FINE).toInt()
        for ((i, line) in text.split('\n').withIndex()) {
            if (i > 0) out.append('\n'); val begin = out.length; val spans = ArrayList<Markdown.Span>().also { Markdown.lineSpans(line, 0, line.length, it) }; val kinds = spans.mapTo(HashSet()) { it.kind }
            val sign = when { Kind.CHECK_DONE in kinds -> "☑"; Kind.CHECK_OPEN in kinds -> "☐"; Kind.BULLET in kinds -> "•"; Kind.NUMBER in kinds -> line.substringBefore(' '); else -> null }
            // Where each letter of the line goes once the signs are out.
            val hidden = BooleanArray(line.length); for (s in spans) if (s.kind == Kind.MARKER) for (k in s.start until s.end) hidden[k] = true; if (sign != null) for (k in 0 until Markdown.prefixLength(line)) hidden[k] = true; val place = IntArray(line.length + 1); if (sign != null) out.append(sign).append("\t")
            for (k in line.indices) { place[k] = out.length; if (!hidden[k]) out.append(line[k]) }; place[line.length] = out.length
            fun put(what: Any, s: Markdown.Span) { if (place[s.end] > place[s.start]) out.setSpan(what, place[s.start], place[s.end], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
            for (s in spans) when (s.kind) {
                Kind.H1, Kind.H2, Kind.H3 -> { put(Letters(bold), s); put(RelativeSizeSpan(EntryFont.HEADINGS[s.kind.ordinal] * .9f), s) }
                Kind.BOLD -> put(Letters(bold), s); Kind.ITALIC -> put(StyleSpan(Typeface.ITALIC), s); Kind.STRIKE -> put(StrikethroughSpan(), s); Kind.LINK -> put(UnderlineSpan(), s); Kind.QUOTE, Kind.CHECK_DONE -> put(ForegroundColorSpan(quiet), s)
                else -> Unit
            }
            if (sign != null) { out.setSpan(LeadingMarginSpan.Standard(0, indent), begin, out.length, Spanned.SPAN_PARAGRAPH); out.setSpan(android.text.style.TabStopSpan.Standard(indent), begin, out.length, Spanned.SPAN_PARAGRAPH) }
        }
        return out
    }
    private class Letters(private val face: Typeface) : android.text.style.MetricAffectingSpan() { override fun updateDrawState(p: TextPaint) { p.typeface = face }; override fun updateMeasureState(p: TextPaint) { p.typeface = face } }

    private fun photo(path: String, paper: Int?): Part? {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(path, size); if (size.outWidth <= 0) return null
        val scale = minOf(COLUMN / size.outWidth, PHOTO / size.outHeight); val w = size.outWidth * scale; val h = size.outHeight * scale
        // Read only when its page is printed, and only as fine as paper shows: about 200 points to an inch.
        return Part(Piece(listOf(h), before = 8f), paper, heavy = true) { c, _ -> var s = 1; while (size.outWidth / (s * 2) >= w * 2.8f) s *= 2; BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })?.let { b -> val left = (COLUMN - w) / 2; c.drawBitmap(b, null, RectF(left, 0f, left + w, h), SMOOTH); b.recycle() } }
    }

    /** A small table for each month: every thing that was followed, and how often each of its faces was picked. */
    private fun faces(entries: List<Note>, who: List<Tracker>): Part? {
        val by = entries.mapNotNull { it.track }.groupBy { it.tracker }; val rows = who.filter { it.id in by }; if (rows.isEmpty()) return null; val high = 26f; val name = pen(9.5f, bold = true); val small = pen(9f, color = quiet)
        return Part(Piece(listOf(rows.size * high + 6f), keep = true, before = 10f)) { c, _ -> rows.forEachIndexed { r, t ->
            val y = r * high + 6f; c.save(); c.scale(1 / FINE, 1 / FINE); c.drawText(t.name.text(context), 0f, (y + 15) * FINE, name); c.restore()
            for (l in Level.entries) { val x = COLUMN * (.34f + .132f * l.ordinal); val n = by.getValue(t.id).count { it.level == l.number }; c.drawBitmap(faceBitmap(context, Character.of(t.character) ?: Character.Cat, l, t.tint, 96), null, RectF(x, y, x + 20, y + 20), if (n == 0) FAINT else SMOOTH); c.save(); c.scale(1 / FINE, 1 / FINE); c.drawText("$n", (x + 24) * FINE, (y + 14) * FINE, small); c.restore() }
        } }
    }

    private fun print(c: Canvas, book: Laid, index: Int) {
        val placed = book.pages[index]
        for ((i, p) in placed.withIndex()) { val part = book.parts[p.piece]; val h = part.piece.lines.subList(p.first, p.end).sum()
            // The paper goes without a break from one piece of an entry to the next.
            if (part.paper != null) { val last = placed.getOrNull(i - 1)?.takeIf { book.parts[it.piece].paper == part.paper && it.piece == p.piece - 1 }; val above = last?.let { it.top + book.parts[it.piece].piece.lines.subList(it.first, it.end).sum() } ?: (p.top - 5); c.drawRect(SIDE - 10, TOP + above, WIDTH - SIDE + 10, TOP + p.top + h + 5, Paint().apply { color = part.paper }) }
        }
        for (p in placed) { c.save(); c.translate(SIDE, TOP + p.top); book.parts[p.piece].draw(c, p); c.restore() }
        val number = set("${index + 2}", pen(8f, color = quiet)); c.save(); c.translate(WIDTH / 2f - number.getLineWidth(0) / FINE / 2, HEIGHT - 34f); c.scale(1 / FINE, 1 / FINE); number.draw(c); c.restore()
    }

    private suspend fun cover(c: Canvas, plan: BookPlan) {
        val green = Moods[4].toArgb(); val place = house.place.first().let { id -> Place.entries.firstOrNull { it.id == id } ?: Place.Hills }; c.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), Paint().apply { color = green })
        fun line(text: String, size: Float, y: Float, bold: Boolean) { val l = set(text, pen(size, bold = bold, color = OnMood.second.toArgb()), 1.1f, WIDTH - 2 * SIDE); c.save(); c.translate(SIDE, y); c.scale(1 / FINE, 1 / FINE); l.draw(c); c.restore() }
        line(plan.title, 44f, 66f, true); line(context.getString(R.string.book_my_diary), 17f, 66f + set(plan.title, pen(44f, bold = true), 1.1f, WIDTH - 2 * SIDE).height / FINE + 8, false)
        val picture = houseBitmap(context, place, WIDTH * 3, 340 * 3); c.drawBitmap(picture, null, RectF(0f, HEIGHT - 340f, WIDTH.toFloat(), HEIGHT.toFloat()), SMOOTH); picture.recycle()
    }
    private companion object { val SMOOTH = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG); val FAINT = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 70 } }
}
