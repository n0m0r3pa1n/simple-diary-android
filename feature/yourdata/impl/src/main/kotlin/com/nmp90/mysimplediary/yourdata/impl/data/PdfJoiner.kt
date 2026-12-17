package com.nmp90.mysimplediary.yourdata.impl.data

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.DataFormatException
import java.util.zip.Inflater

/**
 * Makes one PDF of several that Android has made.
 *
 * Android keeps a PDF in memory until its end, with every photo as bare points: a year with photos would be hundreds of megabytes. So a book is made in parts,
 * and each part is written out here at once, with its photos as JPEG. A part is a list of numbered objects; they get new numbers, and the pages of all parts hang on one root.
 */
internal class PdfJoiner(private val out: OutputStream) {
    private var at = 0L; private val offsets = ArrayList<Long>(); private val roots = ArrayList<Pair<Int, Int>>()
    private fun write(b: ByteArray) { out.write(b); at += b.size }
    private fun write(s: String) = write(s.toByteArray(Charsets.ISO_8859_1))
    private fun place(number: Int) { while (offsets.size <= number) offsets += 0L; offsets[number] = at }
    // 1 is the catalog and 2 the root of the pages; both are written last.
    private var next = 3
    init { write("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n") }

    /** Takes in one whole PDF. Throws [IllegalArgumentException] when it is not built the way Android builds them. */
    fun add(pdf: ByteArray) {
        val part = Part(pdf); val base = next - 1; fun renumber(head: String) = REF.replace(head) { "${it.groupValues[1].toInt() + base} ${it.groupValues[2]} R" }
        val (root, count) = part.pages()
        for ((number, where) in part.objects.toSortedMap()) {
            var (head, stream) = part.read(where); if (stream != null) asJpeg(head, stream)?.let { (h, s) -> head = h; stream = s }
            // The length may be another object; here it is known and written in its place.
            if (stream != null) head = LENGTH.replace(head, "/Length ${stream.size}")
            place(number + base); write("${number + base} 0 obj\n"); write(renumber(head).let { if (number == root) it.trimEnd().removeSuffix(">>") + "\n/Parent 2 0 R>>" else it }); if (stream != null) { write("\nstream\n"); write(stream); write("\nendstream") }; write("\nendobj\n")
            next = maxOf(next, number + base + 1)
        }
        roots += root + base to count
    }

    fun finish() {
        place(2); write("2 0 obj\n<</Type /Pages\n/Kids [${roots.joinToString(" ") { "${it.first} 0 R" }}]\n/Count ${roots.sumOf { it.second }}>>\nendobj\n"); place(1); write("1 0 obj\n<</Type /Catalog\n/Pages 2 0 R>>\nendobj\n")
        val table = at; write("xref\n0 ${offsets.size}\n0000000000 65535 f \n"); for (o in offsets.drop(1)) write(if (o == 0L) "0000000000 65535 f \n" else "%010d 00000 n \n".format(java.util.Locale.ROOT, o))
        write("trailer\n<</Size ${offsets.size}\n/Root 1 0 R>>\nstartxref\n$table\n%%EOF\n"); out.flush()
    }

    /** Where the objects of one file are, by its own table. */
    private class Part(private val b: ByteArray) {
        val objects = HashMap<Int, Int>(); private val trailer: String
        private fun text(from: Int, to: Int) = String(b, from, to - from, Charsets.ISO_8859_1)
        private fun find(what: String, from: Int): Int { val w = what.toByteArray(Charsets.ISO_8859_1); var i = from; while (i <= b.size - w.size) { var k = 0; while (k < w.size && b[i + k] == w[k]) k++; if (k == w.size) return i; i++ }; return -1 }

        init {
            val end = text((b.size - 1_024).coerceAtLeast(0), b.size); val table = Regex("startxref\\s+(\\d+)").findAll(end).lastOrNull()?.groupValues?.get(1)?.toInt(); require(table != null && table < b.size && text(table, minOf(table + 4, b.size)) == "xref") { "no table" }
            val tail = text(table, b.size); trailer = tail.substringAfter("trailer"); var i = 0
            for (line in tail.substringBefore("trailer").lines().drop(1)) { val p = line.trim().split(Regex("\\s+")); if (p.size == 2) i = p[0].toInt() else if (p.size == 3) { if (p[2] == "n") objects[i] = p[0].toInt(); i++ } }
            require(objects.isNotEmpty()) { "no objects" }
        }
        /** The words of an object, and the bytes after them when it is a stream. */
        fun read(where: Int): Pair<String, ByteArray?> {
            val begin = find("obj", where) + 3; val end = find("endobj", begin); val stream = find("stream", begin); require(begin > 2 && end > 0) { "a broken object" }
            if (stream < 0 || stream > end) return text(begin, end).trim() to null
            val head = text(begin, stream).trim(); var from = stream + 6; if (b[from] == '\r'.code.toByte()) from++; if (b[from] == '\n'.code.toByte()) from++
            val length = requireNotNull(LENGTH.find(head)) { "a stream without a length" }.let { m -> if (m.groupValues[2].isEmpty()) m.groupValues[1].toInt() else read(objects.getValue(m.groupValues[1].toInt())).first.trim().toInt() }
            require(from + length <= b.size) { "a cut stream" }; return head to b.copyOfRange(from, from + length)
        }
        private fun ref(words: String, name: String) = requireNotNull(Regex("/$name\\s+(\\d+)\\s+\\d+\\s+R").find(words)) { "no $name" }.groupValues[1].toInt()
        fun pages(): Pair<Int, Int> { val root = ref(read(objects.getValue(ref(trailer, "Root"))).first, "Pages"); return root to requireNotNull(Regex("/Count\\s+(\\d+)").find(read(objects.getValue(root)).first)) { "no count" }.groupValues[1].toInt() }
    }

    private companion object {
        val REF = Regex("(?<![\\d.])(\\d+) (\\d+) R\\b"); val LENGTH = Regex("/Length\\s+(\\d+)(\\s+\\d+\\s+R)?")
        private const val SMALL = 40_000; private const val QUALITY = 84

        /** A photo that was written as bare points, as a JPEG. Newer Androids name the colors by a profile; three bytes for each point show that it is red, green and blue. Null for everything else, which then stays as it is. */
        fun asJpeg(head: String, stream: ByteArray): Pair<String, ByteArray>? {
            if ("/Image" !in head || ("/DeviceRGB" !in head && "/ICCBased" !in head) || "/FlateDecode" !in head || "/DecodeParms" in head || !Regex("/BitsPerComponent\\s+8").containsMatchIn(head)) return null
            fun number(name: String) = Regex("/$name\\s+(\\d+)").find(head)?.groupValues?.get(1)?.toInt() ?: 0
            val w = number("Width"); val h = number("Height"); if (w * h < SMALL) return null
            val points = ByteArray(w * h * 3); val i = Inflater(); try { i.setInput(stream); var n = 0; while (n < points.size) { val k = i.inflate(points, n, points.size - n); if (k == 0 && (i.finished() || i.needsInput())) return null; n += k }; if (i.inflate(ByteArray(1)) != 0) return null } catch (_: DataFormatException) { return null } finally { i.end() }
            val picture = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val row = IntArray(w); for (y in 0 until h) { var p = y * w * 3; for (x in 0 until w) { row[x] = (255 shl 24) or ((points[p].toInt() and 255) shl 16) or ((points[p + 1].toInt() and 255) shl 8) or (points[p + 2].toInt() and 255); p += 3 }; picture.setPixels(row, 0, w, 0, y, w, 1) }
            val jpeg = ByteArrayOutputStream().also { picture.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }.toByteArray(); picture.recycle(); return if (jpeg.size >= stream.size) null else head.replace("/FlateDecode", "/DCTDecode") to jpeg
        }
    }
}
