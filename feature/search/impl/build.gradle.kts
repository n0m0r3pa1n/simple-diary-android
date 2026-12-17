plugins { id("diary.feature.impl") }

dependencies {
    for (m in listOf("art", "markdown", "preferences", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("ai", "appearance", "ask", "calendar", "editor", "notes", "photos", "search", "tracking")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.paging.compose)
    for (c in listOf("testImplementation", "androidTestImplementation")) for (f in listOf("ai", "appearance", "notes", "photos", "tracking")) c(testFixtures(project(":feature:$f:api")))
    for (c in listOf("testImplementation", "androidTestImplementation")) c(testFixtures(project(":common:preferences")))
}
