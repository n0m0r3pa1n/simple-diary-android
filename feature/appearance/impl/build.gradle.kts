plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).run { kotlin.directories.add("src/sharedTest/kotlin"); resources.directories.add("src/sharedTest/resources") } }

dependencies {
    implementation(project(":common:art"))
    implementation(project(":common:markdown"))
    implementation(project(":common:preferences"))
    implementation(project(":common:richtext"))
    implementation(project(":feature:notes:api"))
    implementation(project(":feature:photos:api"))
    implementation(project(":feature:plus:api"))
    implementation(libs.androidx.activity.compose)
    implementation(project(":feature:settings:api"))
    for (c in listOf("testImplementation", "androidTestImplementation")) { c(testFixtures(project(":feature:notes:api"))); c(testFixtures(project(":feature:photos:api"))); c(testFixtures(project(":feature:plus:api"))) }
}
