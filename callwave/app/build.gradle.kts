plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.callwave.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.callwave.app"
        minSdk = 29
        targetSdk = 32 // Keep background call-service behavior compatible; runtime notification permission is requested on Android 13+.
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug"; versionNameSuffix = "-debug" }
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}


dependencies {
    implementation("androidx.activity:activity-ktx:1.9.3")
}
