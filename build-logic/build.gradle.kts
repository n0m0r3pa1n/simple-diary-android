plugins { `kotlin-dsl` }

dependencies {
    implementation(libs.plugin.agp)
    implementation(libs.plugin.kotlin)
    implementation(libs.plugin.kotlin.compose)
    implementation(libs.plugin.kotlin.serialization)
    implementation(libs.plugin.ksp)
    implementation(libs.plugin.metro)
    implementation(libs.plugin.kover)
    implementation(libs.plugin.roborazzi)
    testImplementation(libs.junit)
}

gradlePlugin {
    plugins {
        fun plugin(id: String, type: String) = create(id) { this.id = id; implementationClass = type }
        plugin("diary.feature.api", "FeatureApiPlugin")
        plugin("diary.feature.impl", "FeatureImplPlugin")
        plugin("diary.common.jvm", "CommonJvmPlugin")
        plugin("diary.common.android", "CommonAndroidPlugin")
        plugin("diary.compose", "ComposePlugin")
        plugin("diary.metro", "MetroPlugin")
        plugin("diary.app", "AppPlugin")
        plugin("diary.e2e", "E2ePlugin")
    }
}
