plugins { id("diary.common.android") }

dependencies {
    api(project(":common:base"))
    api(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.auth)
    testImplementation(project(":common:testing"))
}
