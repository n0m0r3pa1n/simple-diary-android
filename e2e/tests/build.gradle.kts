plugins { id("diary.e2e") }

android.namespace = "com.nmp90.mysimplediary.e2e.tests"
// The old app is installed by the upgrade test itself.
android.sourceSets.getByName("main").assets.directories.add(rootProject.file("e2e/fixtures").path)
androidComponents { beforeVariants { it.enable = it.buildType == "release" } }
