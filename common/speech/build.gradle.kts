plugins { id("diary.common.android") }

dependencies {
    api(project(":common:base"))
    api(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(project(":common:testing"))
}
