plugins { id("diary.feature.impl") }

android.sourceSets { for (t in listOf("test", "androidTest")) getByName(t).kotlin.directories.add("src/sharedTest/kotlin") }

dependencies {
    for (m in listOf("art", "markdown", "preferences", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("ask", "editor", "notes", "photos", "plus", "tracking")) implementation(project(":feature:$f:api"))
    for (c in listOf("testImplementation", "androidTestImplementation")) { for (f in listOf("notes", "photos", "plus", "tracking")) c(testFixtures(project(":feature:$f:api"))); c(testFixtures(project(":common:preferences"))) }
}
