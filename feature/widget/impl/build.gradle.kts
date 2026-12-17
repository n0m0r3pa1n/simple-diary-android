plugins { id("diary.feature.impl") }

dependencies {
    implementation(project(":common:art"))
    for (f in listOf("appearance", "applock", "dictation", "editor", "notes", "tracking")) implementation(project(":feature:$f:api"))
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    testImplementation(libs.androidx.glance.appwidget.testing)
    for (c in listOf("testImplementation", "androidTestImplementation")) for (f in listOf("appearance", "applock", "notes", "tracking")) c(testFixtures(project(":feature:$f:api")))
}
