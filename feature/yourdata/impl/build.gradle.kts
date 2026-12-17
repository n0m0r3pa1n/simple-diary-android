plugins { id("diary.feature.impl") }

dependencies {
    for (m in listOf("art", "markdown", "richtext")) implementation(project(":common:$m"))
    for (f in listOf("notes", "settings")) implementation(project(":feature:$f:api"))
    for (c in listOf("testImplementation", "androidTestImplementation")) c(testFixtures(project(":feature:notes:api")))
}
