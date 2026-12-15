plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.cch0928.cinematiccpufix"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.cch0928.cinematiccpufix"
        minSdk = 37
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Provided at runtime by the Xposed framework inside the target process.
    compileOnly("io.github.libxposed:api:101.0.1")
}
