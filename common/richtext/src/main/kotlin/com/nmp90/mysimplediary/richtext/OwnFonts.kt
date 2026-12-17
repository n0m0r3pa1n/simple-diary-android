package com.nmp90.mysimplediary.richtext

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/** The fonts that the person has added. Each is a file whose name says everything about it, so that there is nothing else to keep or to lose. */
object OwnFonts {
    private const val ID = "own:"
    @Volatile private var folder: File? = null
    private val ready = ConcurrentHashMap<String, EntryFont>()

    /** The app says it once, when it starts. */
    fun keepIn(folder: File) { this.folder = folder; ready.clear() }
    /** [scale] makes its letters as large as those of the others. */
    fun fileFor(name: String, label: String, scale: Float): File = File(folder!!, "$name.${(scale * 100).toInt()}.${URLEncoder.encode(label.take(30), "UTF-8").replace("%", "~").replace(".", "~2E")}.font")

    fun all(): List<EntryFont> = folder?.listFiles().orEmpty().sortedBy { it.lastModified() }.mapNotNull(::read)
    fun of(id: String): EntryFont? { if (!id.startsWith(ID)) return null; ready[id]?.let { return it }; val name = id.removePrefix(ID); return folder?.listFiles { f -> f.name.startsWith("$name.") }?.firstNotNullOfOrNull(::read) }
    fun remove(id: String) { folder?.listFiles { f -> f.name.startsWith(id.removePrefix(ID) + ".") }?.forEach { it.delete() }; ready.remove(id) }

    /** The files themselves, for a backup, and one of them put back under its own name. */
    fun files(): List<File> = folder?.listFiles().orEmpty().filter { it.name.endsWith(".font") }
    fun keep(name: String, bytes: ByteArray) { val f = folder ?: return; if (!NAME.matches(name)) return; f.mkdirs(); val half = File(f, "$name.half"); half.writeBytes(bytes); half.renameTo(File(f, name)) }
    private val NAME = Regex("[A-Za-z0-9-]+\\.\\d+\\.[^./\\\\]*\\.font")

    private fun read(file: File): EntryFont? {
        val (name, scale, label) = file.name.removeSuffix(".font").split('.').takeIf { it.size == 3 && file.name.endsWith(".font") } ?: return null
        return ready.getOrPut("$ID$name") { EntryFont("$ID$name", URLDecoder.decode(label.replace("~", "%"), "UTF-8"), false, (scale.toIntOrNull() ?: 100) / 100f, FontFamily(Font(file))) }
    }
}
