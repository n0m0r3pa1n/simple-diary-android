plugins { id("diary.app") }

android {
    namespace = "com.nmp90.mysimplediary.app"
    defaultConfig {
        applicationId = "com.nmp90.mysimplediary"
        // The old app stopped at 6. The new one must be higher to install over it.
        versionCode = 100
        versionName = "2.0"
    }
    androidResources { generateLocaleConfig = true; localeFilters += listOf("en", "bg") }
    // Both languages are always on the phone, because the person may choose one that is not the system's.
    bundle.language.enableSplit = false
    signingConfigs.create("e2e") { storeFile = rootProject.file("e2e/fixtures/e2e-tests-only.keystore"); storePassword = "e2e-tests-only"; keyAlias = "e2e"; keyPassword = "e2e-tests-only" }
    // The models do not run on phones with 32 bits, so their library only takes room there.
    packaging.jniLibs.excludes += listOf("lib/armeabi-v7a/libLiteRt*.so", "lib/armeabi-v7a/liblitert*.so")
    flavorDimensions += "world"
    productFlavors {
        create("play") { dimension = "world" }
        create("dev") { dimension = "world"; applicationIdSuffix = ".dev" }
        // The real app with its own clock and, later, its own shop, Drive, speech and model. The tests in :e2e drive it from outside.
        create("e2e") { dimension = "world"; applicationIdSuffix = ".e2e"; signingConfig = signingConfigs.getByName("e2e") }
    }
    buildTypes { release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "keep.pro") } }
    // "real" is everything that only the end-to-end build replaces.
    sourceSets { for (f in listOf("play", "dev")) getByName(f).kotlin.directories.add("src/real/kotlin") }
}

dependencies {
    for (m in listOf("base", "billing", "database", "drive", "ui", "navigation", "ondeviceai", "preferences", "richtext", "speech")) implementation(project(":common:$m"))
    for (f in listOf("settings", "appearance", "notes", "reminders", "plus", "editor", "tracking", "photos", "journal", "calendar", "search", "applock", "yourdata", "widget", "backup", "insights", "ask", "dictation", "ai")) { implementation(project(":feature:$f:api")); implementation(project(":feature:$f:impl")) }
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.metrox.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(project(":common:testing"))
    testImplementation(libs.sqlite.bundled.jvm)
}
