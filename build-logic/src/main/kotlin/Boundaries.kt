import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalDependency
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.tasks.*
import java.io.File

/** Stops the build before anything is compiled when a module asks for something it must not know. */
internal fun Project.guardDependencies() = afterEvaluate {
    val from = path
    for (c in configurations) {
        if (listOf("api", "implementation", "compileOnly", "runtimeOnly").none { c.name.endsWith(it, ignoreCase = true) }) continue
        val tests = c.name.contains("test", ignoreCase = true)
        // Read, not watched: Gradle does not tell a watcher about libraries that come from the version catalog.
        for (d in c.dependencies) {
            val (to, why) = when (d) {
                is ProjectDependency -> d.path to ModuleRules.project(from, d.path, tests)
                is ExternalDependency -> "${d.group}:${d.name}".let { it to if (tests) null else ModuleRules.library(from, it) }
                else -> continue
            }
            if (why != null) throw GradleException("$from must not depend on $to: $why")
        }
    }
}

@CacheableTask
abstract class CheckSources : DefaultTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val sources: ConfigurableFileCollection
    @get:Input abstract val module: Property<String>
    @get:Internal abstract val root: Property<File>
    @get:OutputFile val done = project.layout.buildDirectory.file("checkSources.txt")

    @TaskAction fun check() {
        val src = root.get()
        val bad = SourceRules.check(sources.files.map {
            val rel = it.relativeTo(src).invariantSeparatorsPath; SourceRules.Source(module.get(), rel.substringBefore('/'), it.name, it.readText())
        })
        if (bad.isNotEmpty()) throw GradleException("Rules from docs/IMPLEMENTATION.md, part 2:\n" + bad.joinToString("\n") { "  - $it" })
        done.get().asFile.writeText("ok")
    }
}

internal fun Project.guardSources() {
    val task = tasks.register("checkSources", CheckSources::class.java) {
        group = "verification"; description = "Checks the module's layers, portability, colors, texts and that every screen is tested."
        module.set(path.substringBeforeLast(":checkSources")); root.set(layout.projectDirectory.dir("src").asFile); sources.from(layout.projectDirectory.dir("src").asFileTree.matching { include("**/*.kt") })
    }
    tasks.matching { it.name == "check" || it.name == "assemble" }.configureEach { dependsOn(task) }
}

@CacheableTask
abstract class CheckScreens : DefaultTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val sources: ConfigurableFileCollection
    @get:Internal abstract val root: Property<File>
    @get:OutputFile val done = project.layout.buildDirectory.file("checkScreens.txt")

    @TaskAction fun check() {
        val bad = SourceRules.checkScreens(sources.files.map { val p = it.relativeTo(root.get()).invariantSeparatorsPath.split('/'); SourceRules.Source(":feature:${p[0]}:${p[1]}", p[3], it.name, it.readText()) })
        if (bad.isNotEmpty()) throw GradleException("Addresses without one screen each:\n" + bad.joinToString("\n") { "  - $it" })
        done.get().asFile.writeText("ok")
    }
}

internal fun Project.guardScreens() {
    val features = rootProject.layout.projectDirectory.dir("feature")
    val task = tasks.register("checkScreens", CheckScreens::class.java) { group = "verification"; description = "Checks that every address of every feature has exactly one screen."; root.set(features.asFile); sources.from(features.asFileTree.matching { include("*/*/src/main/**/*.kt") }) }
    tasks.matching { it.name == "check" || it.name == "preBuild" }.configureEach { dependsOn(task) }
}
