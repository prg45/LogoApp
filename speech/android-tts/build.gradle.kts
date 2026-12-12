plugins {
    alias(libs.plugins.android.library)

}

android {
    namespace = "de.logoapp.speech.androidtts"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 29
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

dependencies {
    api(project(":core:speech"))
    implementation(libs.kotlinx.coroutines.android)
}
