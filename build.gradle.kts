// Everything the modules share is in build-logic. Loading it here once keeps the plugins in one class loader.
plugins {
    id("diary.app") apply false
    alias(libs.plugins.android.legacy.kapt) apply false
}
