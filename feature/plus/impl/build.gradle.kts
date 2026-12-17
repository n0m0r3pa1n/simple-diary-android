plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    implementation(project(":common:billing"))
    implementation(project(":common:preferences"))
    implementation(project(":common:art"))
    implementation(project(":feature:settings:api"))
    implementation(libs.androidx.activity.compose)
    for (c in listOf("testImplementation", "androidTestImplementation")) c(testFixtures(project(":common:preferences")))
}
