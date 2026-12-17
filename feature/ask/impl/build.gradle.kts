plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    for (m in listOf("art", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("editor", "insights", "notes", "photos", "tracking")) implementation(project(":feature:$f:api"))
    for (c in listOf("testImplementation", "androidTestImplementation")) for (f in listOf("insights", "notes", "photos", "tracking")) c(testFixtures(project(":feature:$f:api")))
}
