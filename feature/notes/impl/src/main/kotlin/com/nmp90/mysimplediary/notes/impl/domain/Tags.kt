package com.nmp90.mysimplediary.notes.impl.domain

/** Tags and people, as people write them. */
internal object Tags {
    // After a letter it is a part of something else, such as an address or a link. At least one letter, so that "#1" stays a number.
    private val WRITTEN = Regex("(?<![\\p{L}\\p{N}_/#@&.])([#@](?=[\\p{N}_-]*\\p{L})[\\p{L}\\p{N}_-]+)")
    private val CODE = Regex("```.*?(?:```|\\z)|`[^`\\n]*`|\\]\\([^)]*\\)", RegexOption.DOT_MATCHES_ALL)

    /** Tags written in the text itself, in order. Not in code and not in links. */
    fun inText(text: String): List<String> = WRITTEN.findAll(text.replace(CODE, " ")).map { it.value.trimEnd('-', '_') }.filter { it.length > 1 }.distinctBy(String::lowercase).toList()

    /** A tag typed by hand, or null when it is not one. Spaces become dashes and a missing sign is "#". */
    fun clean(typed: String): String? {
        val sign = if (typed.trim().startsWith("@")) "@" else "#"
        val name = typed.trim().trimStart('#', '@').trim().replace(Regex("\\s+"), "-").filter { it.isLetterOrDigit() || it == '-' || it == '_' }.trim('-', '_')
        return if (name.any(Char::isLetter)) sign + name else null
    }

    /** Everything an entry is tagged with. "#Sport" joins the "#sport" that is [known] already, so there is only one page for both. */
    fun together(chosen: List<String>, text: String, known: Collection<String>): List<String> {
        val spelled = known.associateBy(String::lowercase)
        return (chosen.mapNotNull(::clean) + inText(text)).distinctBy(String::lowercase).map { spelled[it.lowercase()] ?: it }
    }
}
