plugins {
    alias(libs.plugins.android.application)
    // Data binding with Kotlin still needs kapt; Room uses KSP.
    alias(libs.plugins.android.legacy.kapt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.nmp90.mysimplediary"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.nmp90.mysimplediary"
        minSdk = 23
        targetSdk = 37
        versionCode = 6
        versionName = "1.5"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        dataBinding = true
        buildConfig = true
        resValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    flavorDimensions += "default"

    productFlavors {
        create("PlayStore") {
            dimension = "default"
            applicationId = "com.nmp90.mysimplediary"
            resValue("string", "app_name", "My Simple Diary")
        }

        create("Development") {
            dimension = "default"
            applicationId = "com.nmp90.mysimplediary.test"
            resValue("string", "app_name", "My Simple Diary Test")
        }

        // The old app as the end-to-end tests install it before updating to the new one.
        create("Baseline") {
            dimension = "default"
            applicationId = "com.nmp90.mysimplediary.e2e"
            resValue("string", "app_name", "Diary E2E")
            signingConfig = signingConfigs.create("e2e") {
                storeFile = rootProject.file("e2e/fixtures/e2e-tests-only.keystore")
                storePassword = "e2e-tests-only"; keyAlias = "e2e"; keyPassword = "e2e-tests-only"
            }
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // ViewModel and LiveData
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.reactivestreams.ktx)

    // Paging 2: the adapter copies the PagedList once, which relies on Paging 2 loading the first page before delivery.
    // Paging 3's legacy PagedList delivers an empty list first, so the screen stayed empty. Migrate to PagingData in the redesign.
    implementation(libs.androidx.paging.runtime.ktx)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.rxjava2)
    ksp(libs.androidx.room.compiler)

    // RxJava
    implementation(libs.rxjava2)
    implementation(libs.rxandroid2)

    // Markdown rendering (old artifact pulls the pre-AndroidX annotations, which are not needed)
    implementation(libs.markwon) {
        exclude(group = "com.android.support")
    }

    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.cardview)
    implementation(libs.material)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.coordinatorlayout)

    testImplementation(libs.junit)
}
