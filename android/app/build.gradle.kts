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
            val keyStorePath = System.getenv("ANDROID_KEYSTORE_PATH")
            val keyAliasValue = System.getenv("ANDROID_KEY_ALIAS")
            val keyStorePasswordValue = System.getenv("ANDROID_STORE_PASSWORD")
            val keyPasswordValue = System.getenv("ANDROID_KEY_PASSWORD")
            if (!keyStorePath.isNullOrBlank() && !keyAliasValue.isNullOrBlank()
                && !keyStorePasswordValue.isNullOrBlank() && !keyPasswordValue.isNullOrBlank()) {
                signingConfig = signingConfigs.create("publisherUpload") {
                    storeFile = file(keyStorePath)
                    storePassword = keyStorePasswordValue
                    keyAlias = keyAliasValue
                    keyPassword = keyPasswordValue
                }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
