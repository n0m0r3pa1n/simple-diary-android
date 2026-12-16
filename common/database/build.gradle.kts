plugins {
    id("diary.common.android")
    id("com.google.devtools.ksp")
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

// The same tests run on the computer and on a phone, over the databases the old app left.
android.sourceSets {
    for (t in listOf("test", "androidTest")) getByName(t).run { kotlin.directories.add("src/sharedTest/kotlin"); resources.directories.add("fixtures") }
}

dependencies {
    api(project(":common:base"))
    api(libs.androidx.room.runtime)
    api(libs.androidx.room.paging)
    implementation(libs.sqlite.bundled)
    ksp(libs.androidx.room.compiler)
    testImplementation(project(":common:testing"))
    testImplementation(libs.sqlite.bundled.jvm)
    androidTestImplementation(testFixtures(project(":common:base")))
}
