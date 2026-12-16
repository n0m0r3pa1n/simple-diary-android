plugins { id("diary.feature.impl") }

// The tests of the data run on the computer and on a phone.
android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    implementation(project(":common:art"))
    implementation(project(":common:database"))
    implementation(project(":common:markdown"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.sqlite.bundled.jvm)
}
