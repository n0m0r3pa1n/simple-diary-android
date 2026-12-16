package com.nmp90.mysimplediary.art

import android.content.Context
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/** Reads the drawings once and keeps them. They are drawn once, in Sage; the other looks are the same lines with other colors. */
internal class ArtShelf(private val context: Context) {
    private val drawings = ConcurrentHashMap<String, Drawing>()
    private val palettes by lazy { JSONObject(read("palettes.json")) }
    private val tints by lazy { JSONObject(read("tints.json")) }

    private fun read(path: String) = context.assets.open("art/$path").use { it.readBytes().decodeToString() }
    private fun colors(group: String, name: String): Map<String, String> = palettes.getJSONObject(group).optJSONObject(name)?.let { o -> o.keys().asSequence().associateWith(o::getString) }.orEmpty()
    private fun drawing(file: String, variant: String, colors: () -> Map<String, String>) = drawings.getOrPut("$file $variant") { DrawingReader(colors()).read(read(file)) }

    fun face(character: Character, level: Level, tint: Int): Drawing = drawing("characters/${character.id}-${level.id}.svg", "$tint") {
        val set = tints.getJSONArray(character.id); val own = set.getJSONArray(tint.takeIf { it in 0 until set.length() } ?: 0)
        mapOf("#A1A1A1" to own.getString(0), "#A2A2A2" to own.getString(1), "#A3A3A3" to own.getString(2))
    }

    /** The one color of a tint that the eye remembers: the fur of an animal, the skin of a fruit. */
    fun tint(character: Character, tint: Int): androidx.compose.ui.graphics.Color {
        val one = when (character) { Character.Cloud -> 2; Character.Cat, Character.Dog, Character.SleepyDog, Character.Drop -> 1; else -> 0 }
        return androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(tints.getJSONArray(character.id).getJSONArray(tint).getString(one)))
    }

    fun place(place: Place, night: Boolean, rose: Boolean): Drawing { val name = "${place.id}-${if (night) "night" else "day"}"; return drawing("places/$name.svg", if (rose) "rose" else "sage") { if (rose) colors("places", name) else emptyMap() } }

    fun scene(scene: Scene, dark: Boolean, rose: Boolean): Drawing {
        val variant = when { dark && scene.nook -> "nookDark"; dark && rose -> "roseDark"; dark -> "sageDark"; rose -> "rose"; else -> "sage" }
        return drawing("scenes/${scene.id}.svg", variant) { if (variant == "sage") emptyMap() else colors("scenes", variant) }
    }

    companion object {
        @Volatile private var shared: ArtShelf? = null
        fun of(context: Context): ArtShelf = shared ?: synchronized(this) { shared ?: ArtShelf(context.applicationContext).also { shared = it } }
    }
}
