plugins {
    id("com.android.application") version "9.1.1"
}

android {
    namespace = "gay.fatty.ttshelper"
    compileSdk = 36

    defaultConfig {
        applicationId = "gay.fatty.ttshelper"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        create("localDebug") {
            // Reuses the repository-root debug.keystore (git-ignored, generated like CI).
            storeFile = file("../../../debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("localDebug")
        }
    }
}
