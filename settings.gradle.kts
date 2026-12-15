pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "simple-diary-android"
include(":legacy") // the old app, removed in phase 1.11
include(":common:base", ":common:markdown", ":common:preferences")
include(":common:ui", ":common:art", ":common:navigation", ":common:testing", ":common:uitesting")
