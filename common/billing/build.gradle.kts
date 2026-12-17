plugins { id("diary.common.android") }

dependencies {
    api(project(":common:base"))
    api(libs.kotlinx.coroutines.core)
    implementation(libs.play.billing)
    testImplementation(project(":common:testing"))
}
