plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    for (m in listOf("art", "markdown", "ondeviceai", "preferences")) implementation(project(":common:$m"))
    for (f in listOf("ai", "ask", "notes", "plus", "settings")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.lifecycle.process)
    testImplementation(libs.androidx.work.testing)
    for (c in listOf("testImplementation", "androidTestImplementation")) { for (f in listOf("notes", "plus")) c(testFixtures(project(":feature:$f:api"))); c(testFixtures(project(":common:preferences"))) }
}
