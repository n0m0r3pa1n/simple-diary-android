import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.TestExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.kotlin.dsl.*
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

private const val ROOT = "com.nmp90.mysimplediary"
internal fun Project.lib(name: String) = extensions.getByType<VersionCatalogsExtension>().named("libs").findLibrary(name).get()

/** ":feature:settings:impl" becomes "com.nmp90.mysimplediary.settings.impl". */
internal fun Project.namespace() = ROOT + path.removePrefix(":feature").removePrefix(":common").replace(':', '.')

private fun Project.kotlinOptions() {
    extensions.configure<JavaPluginExtension> { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }
    tasks.withType<KotlinCompile>().configureEach { compilerOptions { jvmTarget.set(JvmTarget.JVM_17); allWarningsAsErrors.set(true); freeCompilerArgs.addAll("-opt-in=kotlin.time.ExperimentalTime", "-jvm-default=no-compatibility") } }
    val jdk = extensions.getByType<JavaToolchainService>().launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) }
    tasks.withType<Test>().configureEach { javaLauncher.set(jdk); testLogging { events("failed"); setExceptionFormat("full") } }
}

/** How much of the code the unit tests must reach. Screens, widgets and receivers are not counted: they have tests on a device and end to end instead. */
private fun Project.coverage(atLeast: Int) {
    pluginManager.apply("org.jetbrains.kotlinx.kover")
    extensions.configure<KoverProjectExtension> {
        currentProject { sources { excludedSourceSets.add("testFixtures") } }
        reports {
            filters.excludes { classes("*.di.*", "*.BuildConfig", "*Screen*Kt*", "*Sheet*Kt*", "*Widget*", "*Receiver*", "*ComposableSingletons*", "metro.hints.*", "*MetroFactory*", "*MetroContribution*", "*\$\$serializer"); annotatedBy("androidx.compose.runtime.Composable") }
            verify.rule("lines reached by unit tests") { minBound(atLeast) }
        }
    }
    tasks.matching { it.name == "check" }.configureEach { dependsOn("koverVerify") }
}

private fun Project.plainKotlin() {
    pluginManager.apply("org.jetbrains.kotlin.jvm"); pluginManager.apply("java-test-fixtures")
    guardDependencies(); guardSources(); kotlinOptions()
    extensions.configure<JavaPluginExtension> { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    dependencies { for (t in listOf("junit", "truth", "kotlinx-coroutines-test", "turbine")) "testImplementation"(lib(t)) }
}

private fun Project.android(e: CommonExtension) {
    guardDependencies(); guardSources(); kotlinOptions()
    e.apply {
        namespace = this@android.namespace()
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        defaultConfig.apply { minSdk = 24; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
        compileOptions.apply { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17; isCoreLibraryDesugaringEnabled = true }
        testOptions.unitTests.apply { isIncludeAndroidResources = true }
        lint.apply { abortOnError = true; checkDependencies = false }
    }
    dependencies { "coreLibraryDesugaring"(lib("desugar")) }
}

private fun Project.androidTests() = dependencies {
    for (t in listOf("junit", "truth", "kotlinx-coroutines-test", "turbine")) "testImplementation"(lib(t))
    for (t in listOf("junit", "truth", "kotlinx-coroutines-test", "turbine", "androidx-test-runner", "androidx-test-core", "androidx-test-ext-junit")) "androidTestImplementation"(lib(t))
}

class CommonJvmPlugin : Plugin<Project> { override fun apply(p: Project) { p.plainKotlin(); p.coverage(95) } }

class CommonAndroidPlugin : Plugin<Project> {
    override fun apply(p: Project) = p.run { pluginManager.apply("com.android.library"); extensions.configure<LibraryExtension> { android(this) }; androidTests()
        // Without device tests there is nothing to build for a device, and nothing to download for it.
        if (listOf("src/androidTest", "src/sharedTest").none { file(it).exists() }) extensions.configure<LibraryAndroidComponentsExtension> { beforeVariants { it.androidTest.enable = false } }
    }
}

/** What others may know of a feature: plain Kotlin, with the fakes for tests beside it. */
class FeatureApiPlugin : Plugin<Project> {
    override fun apply(p: Project) = p.run {
        plainKotlin(); pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
        extensions.configure<KotlinJvmProjectExtension> { explicitApi() }
        dependencies { "api"(project(":common:base")); "api"(lib("navigation3-runtime")); "api"(lib("kotlinx-coroutines-core")); "api"(lib("kotlinx-serialization-json")) }
    }
}

class ComposePlugin : Plugin<Project> {
    override fun apply(p: Project) = p.run {
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose"); pluginManager.apply("io.github.takahirom.roborazzi")
        dependencies {
            val bom = platform(lib("compose-bom"))
            for (c in listOf("implementation", "testImplementation", "androidTestImplementation")) c(bom)
            for (l in listOf("compose-ui", "compose-foundation", "compose-material3")) "implementation"(lib(l))
        }
    }
}

class MetroPlugin : Plugin<Project> { override fun apply(p: Project) { p.pluginManager.apply("dev.zacsweers.metro") } }

class FeatureImplPlugin : Plugin<Project> {
    override fun apply(p: Project) = p.run {
        for (id in listOf("diary.common.android", "diary.compose", "diary.metro")) pluginManager.apply(id)
        coverage(85)
        dependencies {
            for (m in listOf(path.removeSuffix("impl") + "api", ":common:base", ":common:ui", ":common:navigation")) "implementation"(project(m))
            for (l in listOf("androidx-lifecycle-runtime-compose", "androidx-lifecycle-viewmodel-compose", "metrox-viewmodel-compose")) "implementation"(lib(l))
            for (c in listOf("testImplementation", "androidTestImplementation")) { c(project(":common:uitesting")); c(testFixtures(project(path.removeSuffix("impl") + "api"))); c(testFixtures(project(":common:base"))) }
            "testImplementation"(project(":common:testing"))
        }
    }
}

class AppPlugin : Plugin<Project> {
    override fun apply(p: Project) = p.run {
        pluginManager.apply("com.android.application"); extensions.configure<ApplicationExtension> { android(this); defaultConfig.targetSdk = 37 }
        for (id in listOf("diary.compose", "diary.metro")) pluginManager.apply(id)
        androidTests(); guardScreens()
    }
}

/** Tests that live outside the app and drive the installed, shrunk build like a person would. */
class E2ePlugin : Plugin<Project> {
    override fun apply(p: Project) = p.run {
        pluginManager.apply("com.android.test")
        extensions.configure<TestExtension> {
            android(this); defaultConfig.targetSdk = 37; targetProjectPath = ":app"
            experimentalProperties["android.experimental.self-instrumenting"] = true
            flavorDimensions += "world"; productFlavors.create("e2e") { dimension = "world" }
            val signing = signingConfigs.create("e2e") { storeFile = rootProject.file("e2e/fixtures/e2e-tests-only.keystore"); storePassword = "e2e-tests-only"; keyAlias = "e2e"; keyPassword = "e2e-tests-only" }
            buildTypes.maybeCreate("release").signingConfig = signing
        }
        dependencies { for (l in listOf("junit", "truth", "androidx-test-runner", "androidx-test-core", "androidx-test-ext-junit", "androidx-uiautomator")) "implementation"(lib(l)) }
    }
}
