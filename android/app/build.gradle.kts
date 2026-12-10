plugins {
    id("com.android.application")
}

android {
    namespace = "com.healcut.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.healcut.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
