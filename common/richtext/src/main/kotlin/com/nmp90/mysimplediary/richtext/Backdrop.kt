package com.nmp90.mysimplediary.richtext

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.roundToInt

/**
 * What an entry is written on. [id] is kept with the entry, in exports and in backups, so it never changes.
 * Every backdrop brings its own [ink]; it does not follow the theme, because the picture does not.
 */
@Immutable sealed class Backdrop(val id: String, val free: Boolean, val dark: Boolean) {
    /** The color of lists and of the sheet under long texts. */
    abstract val paper: Color
    val ink: Color get() = if (dark) Color(0xFFFFFFFE) else Color(0xFF1B1D1C)
    val quietInk: Color get() = if (dark) Color(0xFFE3E4EC) else Color(0xFF3F4542)

    class Plain internal constructor(name: String, override val paper: Color, dark: Boolean = false) : Backdrop("color:$name", true, dark)

    /** [focus] is where its small copies look, from 0 at the top to 1 at the bottom. */
    class Picture internal constructor(internal val file: String, val group: Group, override val paper: Color, val focus: Float, free: Boolean = false, dark: Boolean = false) : Backdrop("scene:$file", free, dark)

    /**
     * A photo of the person. Its ink, its [paper] and the [veil] that keeps the words readable were measured once, when it was chosen, and are in the [id]:
     * so an entry looks the same on every phone, and is readable also where the photo is missing.
     */
    class Own internal constructor(val photo: String, override val paper: Color, dark: Boolean, val veil: Float) :
        Backdrop("photo:$photo:${if (dark) "dark" else "light"}:${(paper.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0')}:${(veil * 100).roundToInt()}", false, dark)

    override fun equals(other: Any?): Boolean = other is Backdrop && other.id == id
    override fun hashCode(): Int = id.hashCode()

    enum class Group { Seasons, Animals, Nature }

    companion object {
        val colors = listOf(
            Plain("paper", Color(0xFFFFFFFE)), Plain("sage", Color(0xFFE4F1E8)), Plain("mint", Color(0xFFD9F0EA)), Plain("sky", Color(0xFFDFECF8)), Plain("lavender", Color(0xFFEAE3F6)), Plain("rose", Color(0xFFF8E1E6)),
            Plain("peach", Color(0xFFFCE6D8)), Plain("butter", Color(0xFFFBF1CF)), Plain("sand", Color(0xFFF1E9DC)), Plain("stone", Color(0xFFE3E6E4)), Plain("dusk", Color(0xFF3B3A5C), dark = true), Plain("forest", Color(0xFF264238), dark = true))
        val pictures = listOf(
            Picture("spring-orchard", Group.Seasons, Color(0xFFFCE9EC), .86f, free = true), Picture("spring-tulips", Group.Seasons, Color(0xFFF6EFE0), .86f), Picture("summer-sea", Group.Seasons, Color(0xFFFCE5D6), .84f, free = true), Picture("summer-sunflowers", Group.Seasons, Color(0xFFFBF1CF), .92f),
            Picture("autumn-lake", Group.Seasons, Color(0xFFFBEBD6), .84f, free = true), Picture("winter-aurora", Group.Seasons, Color(0xFF1B2B44), .77f, free = true, dark = true),
            Picture("animal-fox", Group.Animals, Color(0xFFFBEBDA), .9f, free = true), Picture("animal-cat", Group.Animals, Color(0xFF3B3158), .79f, dark = true), Picture("animal-whale", Group.Animals, Color(0xFFEAE3F6), .74f), Picture("animal-owl", Group.Animals, Color(0xFF232F55), .78f, dark = true), Picture("animal-penguins", Group.Animals, Color(0xFFE3ECF5), .92f), Picture("animal-bunny", Group.Animals, Color(0xFFF0F3DC), .92f),
            Picture("calm-mist", Group.Nature, Color(0xFFE6EEEA), .8f, free = true), Picture("calm-lavender", Group.Nature, Color(0xFFF1E6F2), .82f), Picture("calm-camp", Group.Nature, Color(0xFF1F2A44), .96f, dark = true), Picture("calm-stones", Group.Nature, Color(0xFFE4ECEA), .9f))
        val all: List<Backdrop> = colors + pictures
        private val byId = all.associateBy { it.id }

        /** Null for an entry without one, and also for a name this version does not know: the entry is then shown as usual and keeps the name. */
        fun of(id: String?): Backdrop? = byId[id] ?: id?.let(OWN::matchEntire)?.destructured?.let { (photo, ink, paper, veil) -> Own(photo, Color(0xFF000000 or paper.toLong(16)), ink == "dark", veil.toInt() / 100f) }
        private val OWN = Regex("photo:([A-Za-z0-9-]+):(dark|light):([0-9a-f]{6}):(\\d{1,2})")
    }
}
