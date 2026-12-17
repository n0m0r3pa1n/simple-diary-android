plugins { id("diary.feature.impl") }

dependencies {
    for (m in listOf("art", "markdown", "preferences", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("appearance", "dictation", "notes", "photos", "plus", "settings", "tracking")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.activity.compose)
    for (c in listOf("testImplementation", "androidTestImplementation")) { for (f in listOf("appearance", "notes", "photos", "plus", "tracking")) c(testFixtures(project(":feature:$f:api"))); c(testFixtures(project(":common:preferences"))) }
}
