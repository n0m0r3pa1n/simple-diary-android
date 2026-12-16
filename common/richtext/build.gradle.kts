plugins {
    id("diary.common.android")
    id("diary.compose")
}

dependencies {
    api(project(":common:ui"))
    api(project(":common:art"))
    implementation(project(":common:markdown"))
    testImplementation(project(":common:testing"))
    testImplementation(project(":common:uitesting"))
    androidTestImplementation(project(":common:uitesting"))
}
