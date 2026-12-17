package com.nmp90.mysimplediary.richtext

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.nmp90.mysimplediary.ui.Nunito

/** The letters of an entry. All have Cyrillic. [id] is kept with the entry and never changes; [scale] makes the small-looking ones as large as the rest. */
@Immutable class EntryFont internal constructor(val id: String, val label: String, val free: Boolean, val scale: Float, val family: FontFamily) {
    override fun equals(other: Any?): Boolean = other is EntryFont && other.id == id
    override fun hashCode(): Int = id.hashCode()
    override fun toString(): String = id

    /** The text of an entry when the person reads at [size], which is the size of Nunito. */
    fun text(size: Int = DEFAULT_SIZE): TextStyle = style(size * scale, 1.5f, FontWeight.Normal)
    fun heading(size: Int = DEFAULT_SIZE, level: Int = 1): TextStyle = style(size * HEADINGS[level - 1] * scale, 1.25f, FontWeight.Bold)
    private fun style(size: Float, line: Float, weight: FontWeight): TextStyle { val s: TextUnit = size.sp; return TextStyle(fontFamily = family, fontSize = s, lineHeight = s * line, fontWeight = weight, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)) }

    companion object {
        val Friendly = EntryFont("nunito", "Nunito", true, 1f, Nunito)
        val Bookish = EntryFont("literata", "Literata", true, 1f, two(R.font.literata_400, R.font.literata_700))
        val Handwritten = EntryFont("caveat", "Caveat", true, 1.24f, two(R.font.caveat_400, R.font.caveat_700))
        val Elegant = EntryFont("lora", "Lora", false, 1f, two(R.font.lora_400, R.font.lora_700))
        val Round = EntryFont("comfortaa", "Comfortaa", false, .94f, two(R.font.comfortaa_400, R.font.comfortaa_700))
        val Playful = EntryFont("pangolin", "Pangolin", false, 1.03f, FontFamily(Font(R.font.pangolin_400)))
        val Script = EntryFont("marck", "Marck Script", false, 1.16f, FontFamily(Font(R.font.marck_400)))
        val Typewriter = EntryFont("jetbrains", "JetBrains Mono", false, .9f, two(R.font.jetbrains_400, R.font.jetbrains_700))
        /** Those that come with the app. The ones of the person are in [OwnFonts]. */
        val entries: List<EntryFont> = listOf(Friendly, Bookish, Handwritten, Elegant, Round, Playful, Script, Typewriter)

        const val DEFAULT_SIZE = 17
        val SIZES = 14..21
        /** How much larger than the text the three headings are. */
        val HEADINGS = listOf(1.6f, 1.3f, 1.12f)
        /** An entry without a font, or with one this version does not know, is in the usual one. */
        fun of(id: String?): EntryFont = entries.firstOrNull { it.id == id } ?: id?.let(OwnFonts::of) ?: Friendly
    }
}

// Separate files for the two weights, because Android 7 cannot vary one file.
private fun two(regular: Int, bold: Int) = FontFamily(Font(regular, FontWeight.Normal), Font(bold, FontWeight.Bold))
