plugins {
    id("com.android.application")
}

// Optional release signing, supplied by the maintainer outside the repo
// (environment variables or Gradle properties). Without them the release
// build stays unsigned, which is what CI produces; the APK attached to
// GitHub Releases is signed with the maintainer's release key.
val releaseStoreFile: String? =
    System.getenv("RELEASE_STORE_FILE") ?: findProperty("releaseStoreFile") as String?
val releaseStorePassword: String? =
    System.getenv("RELEASE_STORE_PASSWORD") ?: findProperty("releaseStorePassword") as String?
val releaseKeyAlias: String? =
    System.getenv("RELEASE_KEY_ALIAS") ?: findProperty("releaseKeyAlias") as String?
val releaseKeyPassword: String? =
    System.getenv("RELEASE_KEY_PASSWORD") ?: findProperty("releaseKeyPassword") as String?

android {
    namespace = "io.github.cch0928.cinematiccpufix"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.cch0928.cinematiccpufix"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.1.0"
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (releaseStoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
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
