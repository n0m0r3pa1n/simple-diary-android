plugins {
    id("diary.feature.impl")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    for (m in listOf("art", "markdown", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("backup", "notes", "photos", "settings", "tracking")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.serialization.json)
    for (c in listOf("testImplementation", "androidTestImplementation")) for (f in listOf("notes", "photos", "tracking")) c(testFixtures(project(":feature:$f:api")))
}
