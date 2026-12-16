plugins {
    id("diary.common.android")
    id("diary.compose")
}

dependencies {
    api(project(":common:base"))
    implementation(libs.androidx.core.ktx)
    testImplementation(project(":common:testing"))
    testImplementation(project(":common:uitesting"))
    androidTestImplementation(project(":common:uitesting"))
}
