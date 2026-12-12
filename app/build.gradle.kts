plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "de.logoapp"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "de.logoapp"
        minSdk = 29
        targetSdk = 36
        // Every CI build gets a higher version code, so Android installs it as an update.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "0.5.0"

        // Current tablets use 64-bit ARM processors; leaving out x86 and 32-bit ARM keeps the
        // APK about 30 MB smaller.
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    // One fixed key for all builds from CI, so that a new build installs over the old one
    // and keeps the app's data. CI decrypts it from signing/ (see docs/SIGNING.md); local
    // builds without it use the usual debug key.
    val sharedKey = System.getenv("LOGOAPP_KEYSTORE")?.let(::file)?.takeIf { it.exists() }
    signingConfigs {
        if (sharedKey != null) {
            create("shared") {
                storeFile = sharedKey
                storeType = "pkcs12"
                storePassword = System.getenv("LOGOAPP_KEYSTORE_PASSWORD")
                keyAlias = "logoapp"
                keyPassword = System.getenv("LOGOAPP_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (sharedKey != null) signingConfig = signingConfigs.getByName("shared")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // The APK people install is the release build; without the shared key it falls back
            // to the debug key so local and fork builds still produce an installable APK.
            signingConfig = signingConfigs.getByName(if (sharedKey != null) "shared" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Always write the screenshots (Roborazzi only records when asked to).
        unitTests.all { it.systemProperty("roborazzi.test.record", "true") }
    }
}

dependencies {
    implementation(project(":core:game"))
    implementation(project(":core:progress"))
    implementation(project(":speech:android-tts"))
    implementation(project(":speech:vosk"))
    implementation(project(":game:hoer-genau"))
    implementation(project(":game:silben-trommel"))
    implementation(project(":game:was-ist-das"))
    implementation(project(":game:bildertafel"))
    implementation(project(":game:bilder-kino"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    // Screenshot tests: render screens on the JVM (Robolectric) and save them as PNGs.
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
