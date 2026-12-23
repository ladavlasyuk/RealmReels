plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.realmreels.skaghotcmqc"
    compileSdk { version = release(37) }

    defaultConfig {
        applicationId = "com.realmreels.skaghotcmqc"
        minSdk = 26
        targetSdk = 37
        versionCode = 10
        versionName = "1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        debug {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "debug-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
