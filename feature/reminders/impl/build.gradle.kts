plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    implementation(project(":common:preferences"))
    implementation(libs.androidx.core.ktx)
    androidTestImplementation(testFixtures(project(":common:preferences")))
}
