plugins {
    id("diary.common.android")
    id("diary.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":common:base"))
    api(libs.navigation3.runtime)
    implementation(project(":common:ui"))
    implementation(libs.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(project(":common:testing"))
    testImplementation(project(":common:uitesting"))
    androidTestImplementation(project(":common:uitesting"))
}
