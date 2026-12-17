plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    for (m in listOf("art", "preferences")) implementation(project(":common:$m"))
    for (f in listOf("editor", "notes", "settings")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.activity.compose)
    for (c in listOf("testImplementation", "androidTestImplementation")) c(testFixtures(project(":feature:notes:api")))
    implementation(libs.androidx.core.ktx)
    androidTestImplementation(testFixtures(project(":common:preferences")))
}
