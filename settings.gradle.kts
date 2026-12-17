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
include(":app")
include(":common:base", ":common:markdown", ":common:preferences", ":common:database")
include(":common:ui", ":common:art", ":common:navigation", ":common:richtext", ":common:billing", ":common:drive", ":common:speech", ":common:ondeviceai", ":common:testing", ":common:uitesting")
include(":feature:settings:api", ":feature:settings:impl", ":feature:appearance:api", ":feature:appearance:impl")
include(":feature:notes:api", ":feature:notes:impl", ":feature:reminders:api", ":feature:reminders:impl")
include(":feature:plus:api", ":feature:plus:impl")
include(":feature:editor:api", ":feature:editor:impl")
include(":feature:tracking:api", ":feature:tracking:impl")
include(":feature:photos:api", ":feature:photos:impl")
include(":feature:applock:api", ":feature:applock:impl", ":feature:yourdata:api", ":feature:yourdata:impl")
include(":feature:widget:api", ":feature:widget:impl")
include(":feature:journal:api", ":feature:journal:impl", ":feature:calendar:api", ":feature:calendar:impl", ":feature:search:api", ":feature:search:impl")
include(":feature:backup:api", ":feature:backup:impl")
include(":feature:insights:api", ":feature:insights:impl", ":feature:ask:api", ":feature:ask:impl")
include(":feature:dictation:api", ":feature:dictation:impl")
include(":feature:ai:api", ":feature:ai:impl")
include(":e2e:tests")
