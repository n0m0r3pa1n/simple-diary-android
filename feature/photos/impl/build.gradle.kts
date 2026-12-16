plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    implementation(project(":feature:notes:api"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.exifinterface)
}
