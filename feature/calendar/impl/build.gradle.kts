plugins { id("diary.feature.impl") }

dependencies {
    for (m in listOf("art", "markdown", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("appearance", "calendar", "editor", "notes", "photos", "plus", "search", "tracking")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.paging.compose)
    for (c in listOf("testImplementation", "androidTestImplementation")) for (f in listOf("appearance", "notes", "photos", "plus", "tracking")) c(testFixtures(project(":feature:$f:api")))
}
