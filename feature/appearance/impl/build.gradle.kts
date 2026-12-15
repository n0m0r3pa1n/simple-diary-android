plugins { id("diary.feature.impl") }

dependencies {
    implementation(project(":common:art"))
    implementation(project(":common:preferences"))
    implementation(project(":feature:settings:api"))
}
