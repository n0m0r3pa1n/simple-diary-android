plugins { id("diary.feature.impl") }

dependencies {
    for (m in listOf("art", "markdown", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("appearance", "backup", "calendar", "dictation", "editor", "notes", "photos", "search", "tracking")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.paging.compose)
    for (c in listOf("testImplementation", "androidTestImplementation")) for (f in listOf("appearance", "notes", "photos", "tracking")) c(testFixtures(project(":feature:$f:api")))
}
