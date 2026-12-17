package com.nmp90.mysimplediary.appearance.impl.domain

/** What has to be known of a font before it is taken: that it is one, which letters it has, and how tall its small letters are. */
internal class FontFile private constructor(private val has: (Int) -> Boolean, private val xHeight: Float) {
    val cyrillic: Boolean get() = "АБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЬЮЯабвгдежзийклмнопрстуфхцчшщъьюя".all { has(it.code) }
    val latin: Boolean get() = (('a'..'z') + ('A'..'Z')).all { has(it.code) }
    /** Makes its letters as tall as those of Nunito, within reason. */
    val scale: Float get() = if (xHeight <= 0) 1f else (NUNITO / xHeight).coerceIn(.8f, 1.35f)

    companion object {
        private const val NUNITO = .484f

        /** Null for anything that is not a whole .ttf or .otf file. */
        fun read(bytes: ByteArray): FontFile? = try { parse(Bytes(bytes)) } catch (_: IndexOutOfBoundsException) { null }

        private class Bytes(val b: ByteArray) {
            fun u8(at: Int) = b[at].toInt() and 255
            fun u16(at: Int) = u8(at) shl 8 or u8(at + 1)
            fun s16(at: Int) = u16(at).toShort().toInt()
            fun i32(at: Int) = (u16(at) shl 16 or u16(at + 2)).also { if (it < 0) throw IndexOutOfBoundsException() }
            fun tag(at: Int) = String(CharArray(4) { u8(at + it).toChar() })
        }

        private fun parse(b: Bytes): FontFile? {
            if (b.u16(0) shl 16 or b.u16(2) != 0x00010000 && b.tag(0) !in setOf("OTTO", "true")) return null
            val tables = (0 until b.u16(4)).associate { val at = 12 + it * 16; b.tag(at) to b.i32(at + 8).also { start -> if (start + b.i32(at + 12) > b.b.size) return null } }
            val head = tables["head"] ?: return null; if (listOf("cmap", "hhea", "hmtx", "maxp").any { it !in tables } || listOf("glyf", "CFF ", "CFF2").none { it in tables }) return null
            val em = b.u16(head + 18); if (em == 0) return null
            val os2 = tables["OS/2"]; val x = if (os2 != null && b.u16(os2) >= 2) b.s16(os2 + 86) else 0
            return FontFile(letters(b, tables.getValue("cmap")) ?: return null, x / em.toFloat())
        }

        /** Which letters there are, from the table that phones read: whole Unicode when the font has it, otherwise its first part. */
        private fun letters(b: Bytes, cmap: Int): ((Int) -> Boolean)? {
            val parts = (0 until b.u16(cmap + 2)).map { val at = cmap + 4 + it * 8; Triple(b.u16(at), b.u16(at + 2), cmap + b.i32(at + 4)) }.filter { (p, e, _) -> p == 0 || p == 3 && (e == 1 || e == 10) }
            parts.firstOrNull { b.u16(it.third) == 12 }?.let { (_, _, at) -> val groups = List(b.i32(at + 12)) { g -> val s = at + 16 + g * 12; b.i32(s)..b.i32(s + 4) }; return { c -> groups.any { c in it } } }
            val at = parts.firstOrNull { b.u16(it.third) == 4 }?.third ?: return null; val twice = b.u16(at + 6); val ends = at + 14; val starts = ends + twice + 2; val deltas = starts + twice; val offsets = deltas + twice
            val there = HashSet<Int>()
            for (i in 0 until twice step 2) { val offset = b.u16(offsets + i)
                for (c in b.u16(starts + i)..b.u16(ends + i)) if (c != 0xFFFF) { val g = if (offset == 0) c + b.u16(deltas + i) and 0xFFFF else b.u16(offsets + i + offset + (c - b.u16(starts + i)) * 2); if (g != 0) there += c }
            }
            return { it in there }
        }
    }
}
