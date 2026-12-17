plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    for (m in listOf("art", "markdown", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("ai", "editor", "insights", "notes", "photos", "tracking")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.activity.compose)
    for (c in listOf("testImplementation", "androidTestImplementation")) for (f in listOf("ai", "insights", "notes", "photos", "tracking")) c(testFixtures(project(":feature:$f:api")))
}
