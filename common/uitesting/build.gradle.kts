plugins {
    id("diary.common.android")
    id("diary.compose")
}

// Used in src/test and src/androidTest alike, so nothing here may need a device or Robolectric.
dependencies {
    api(project(":common:ui"))
    api(platform(libs.compose.bom))
    api(libs.compose.ui.test)
    api(libs.compose.ui.test.manifest)
    api(libs.junit)
    api(libs.truth)
}
