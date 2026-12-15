plugins {
    id("diary.common.android")
    id("diary.compose")
}

// Pictures and Robolectric, for src/test only.
dependencies {
    api(project(":common:uitesting"))
    api(testFixtures(project(":common:base")))
    api(testFixtures(project(":common:preferences")))
    api(libs.robolectric)
    api(libs.roborazzi)
    api(libs.roborazzi.compose)
    api(libs.androidx.test.core)
    api(libs.androidx.test.ext.junit)
}
