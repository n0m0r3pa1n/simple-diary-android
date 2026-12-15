plugins { id("diary.common.jvm") }

dependencies {
    api(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.datastore.preferences.core)
}
