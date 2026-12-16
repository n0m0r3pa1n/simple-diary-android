plugins { id("diary.feature.api") }

dependencies {
    api(libs.androidx.paging.common)
    testFixturesApi(libs.truth)
    testFixturesApi(libs.androidx.paging.testing)
    testFixturesApi(testFixtures(project(":common:base")))
}
