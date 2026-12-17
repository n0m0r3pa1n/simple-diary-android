plugins { id("diary.feature.impl") }

dependencies {
    for (m in listOf("art", "preferences")) implementation(project(":common:$m"))
    for (f in listOf("appearance", "settings")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.biometric.compose)
    for (c in listOf("testImplementation", "androidTestImplementation")) { c(testFixtures(project(":common:preferences"))); c(testFixtures(project(":feature:appearance:api"))) }
}
