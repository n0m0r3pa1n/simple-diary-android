plugins { id("diary.common.android") }

dependencies {
    api(project(":common:base"))
    api(libs.kotlinx.coroutines.core)
    implementation(libs.litertlm)
    testImplementation(project(":common:testing"))
}
