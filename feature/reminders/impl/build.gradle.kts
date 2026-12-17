plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    for (m in listOf("art", "preferences")) implementation(project(":common:$m"))
    for (f in listOf("dictation", "editor", "notes", "plus", "settings")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.activity.compose)
    for (c in listOf("testImplementation", "androidTestImplementation")) for (f in listOf("notes", "plus")) c(testFixtures(project(":feature:$f:api")))
    implementation(libs.androidx.core.ktx)
    androidTestImplementation(testFixtures(project(":common:preferences")))
}
