plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.voicefx.studio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.voicefx.studio"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // FFmpegKit's original Maven artifacts were retired; use the maintained LGPL drop-in.
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.9")
}
