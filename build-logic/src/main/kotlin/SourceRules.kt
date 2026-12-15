/** What a source file may contain, by the module and package it is in. The reasons are in docs/IMPLEMENTATION.md, part 2. */
object SourceRules {
    class Source(val module: String, val set: String, val name: String, val text: String) {
        val pkg = Regex("^package ([\\w.]+)", RegexOption.MULTILINE).find(text)?.groupValues?.get(1).orEmpty()
        val imports = Regex("^import ([\\w.*]+)", RegexOption.MULTILINE).findAll(text).map { it.groupValues[1] }.toList()
        val layer get() = Regex("\\.(?:api|impl)\\.(ui|data|domain|di)(?:\\.|$)").find(pkg)?.groupValues?.get(1)
    }

    private val portable = setOf(":common:base", ":common:markdown")
    private val portableAndroidx = listOf("androidx.navigation3.runtime.", "androidx.paging.PagingData")
    private val screen = Regex("@Composable\\s+(?:internal |public )?fun (\\w+(?:Screen|Sheet))\\(")

    fun check(sources: List<Source>): List<String> = sources.filter { it.set == "main" }.flatMap(::file) + untested(sources)

    private val address = Regex("(?:data object|data class|object|class) (\\w+)(?:\\([^{]*?\\))? : NavKey")
    private val drawn = Regex("\\bscreen<(\\w+)>")

    /** Every address has exactly one screen, across all features. */
    fun checkScreens(sources: List<Source>): List<String> {
        val main = sources.filter { it.set == "main" }; val screens = main.flatMap { s -> drawn.findAll(s.text).map { it.groupValues[1] } }.groupingBy { it }.eachCount()
        val keys = main.filter { it.module.endsWith(":api") }.flatMap { s -> address.findAll(s.text).map { it.groupValues[1] } }
        return keys.mapNotNull { k -> when (screens[k] ?: 0) { 1 -> null; 0 -> "$k has no screen; register it with screen<$k> in its impl"; else -> "$k has more than one screen" } } + (screens.keys - keys.toSet()).map { "$it is drawn but is not an address in any api" }
    }

    private fun file(s: Source): List<String> = buildList {
        fun bad(why: String) { add("${s.module} ${s.name}: $why") }
        val isFeature = s.module.startsWith(":feature")
        if (s.module.endsWith(":api") || s.module in portable || (isFeature && s.layer == "domain")) s.imports
            .filter { i -> (i.startsWith("android.") || i.startsWith("java.") || i.startsWith("androidx.")) && portableAndroidx.none { i.startsWith(it) } }
            .forEach { bad("$it does not exist on iOS; put it behind an interface") }
        if (!isFeature) return@buildList
        if (s.layer == null) bad("package ${s.pkg} must be one of ui, data, domain or di")
        if (s.layer == "domain") s.imports.filter { Regex("\\.(?:api|impl)\\.(?:ui|data)\\.").containsMatchIn(it) }.forEach { bad("domain must not know $it") }
        if (s.layer == "ui") {
            s.imports.filter { Regex("\\.impl\\.data\\.").containsMatchIn(it) }.forEach { bad("ui must not know $it") }
            if (Regex("\\bColor\\(0x|\\bColor\\.(?!Transparent|Unspecified)[A-Z]").containsMatchIn(s.text)) bad("colors come from the theme, not from the screen")
            if (Regex("(?:Text\\(|text = |contentDescription = )\"[^\"$]*\\p{L}").containsMatchIn(s.text)) bad("texts come from string resources")
        }
    }

    /** Every screen and sheet has a UI test on a device and pictures. */
    private fun untested(sources: List<Source>): List<String> = sources.filter { it.set == "main" && it.module.startsWith(":feature") }.flatMap { s ->
        screen.findAll(s.text).map { it.groupValues[1] }.flatMap { name ->
            listOf("androidTest" to "${name}Test", "test" to "${name}PictureTest")
                .filter { (set, test) -> sources.none { it.module == s.module && it.set == set && it.text.contains("class $test") } }
                .map { (set, test) -> "${s.module} ${s.name}: $name has no $test in src/$set" }
        }.toList()
    }
}
