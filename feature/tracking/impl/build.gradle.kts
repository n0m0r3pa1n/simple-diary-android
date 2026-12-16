plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    for (m in listOf("art", "database", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("appearance", "notes", "settings")) implementation(project(":feature:$f:api"))
    for (c in listOf("testImplementation", "androidTestImplementation")) for (f in listOf("appearance", "notes")) c(testFixtures(project(":feature:$f:api")))
    testImplementation(libs.sqlite.bundled.jvm)
}
