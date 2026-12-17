/** Who may depend on whom. The reasons are in docs/IMPLEMENTATION.md, part 2. */
object ModuleRules {
    private val feature = Regex(":feature:([a-z]+):(api|impl)")
    private val service = Regex(":common:([a-z]+):(api|impl)")
    private val testOnly = setOf(":common:testing", ":common:uitesting")
    /** What talks to others outside the phone has one owner each. */
    private val owners = mapOf(":common:billing" to ":feature:plus:impl", ":common:drive" to ":feature:backup:impl", ":common:speech" to ":feature:dictation:impl", ":common:ondeviceai" to ":feature:ai:impl")
    private val databaseUsers = setOf(":feature:notes:impl", ":feature:tracking:impl")

    /** Libraries an api may show to others: plain Kotlin that also exists for iOS. */
    private val apiLibraries = listOf("org.jetbrains", "org.jetbrains.kotlin", "org.jetbrains.kotlinx", "androidx.navigation3:navigation3-runtime", "androidx.paging:paging-common")

    private fun isImpl(path: String) = path.endsWith(":impl") && (feature.matches(path) || service.matches(path))
    private fun isApi(path: String) = path.endsWith(":api")
    private fun assembles(path: String) = path == ":app" || path.startsWith(":e2e")

    /** Returns why [from] must not depend on [to], or null when it may. */
    fun project(from: String, to: String, inTests: Boolean): String? = when {
        from == to -> null
        assembles(from) -> null
        to == ":app" || to.startsWith(":e2e") -> "only the end-to-end tests know the app"
        from.startsWith(":common") && to.startsWith(":feature") -> "common must not know any feature, not even its api"
        isImpl(to) -> "an impl is visible only to :app; depend on ${to.removeSuffix(":impl")}:api"
        to in testOnly && !inTests && from !in testOnly -> "$to is for tests only"
        to == ":common:database" && from !in databaseUsers -> "only notes and tracking touch the database; use their api"
        to in owners && owners[to] != from -> "only ${owners[to]} may use $to"
        isApi(from) && !inTests && to != ":common:base" && !feature.matches(to) -> "an api may use only :common:base and the api of another feature"
        else -> null
    }

    /** Returns why the api module [from] must not show the library [notation] ("group:name"), or null when it may. */
    fun library(from: String, notation: String): String? =
        if (!isApi(from) || apiLibraries.any { notation == it || notation.substringBefore(':') == it }) null
        else "an api is plain Kotlin; $notation belongs in impl"
}
