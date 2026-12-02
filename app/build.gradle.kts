plugins {
    alias(libs.plugins.android.application) // AGP 9 provides built-in Kotlin
}

android {
    namespace = "com.lazydevs.gravel"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.lazydevs.gravel"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
        ndk {
            //noinspection ChromeOsAbiSupport
            abiFilters += setOf("arm64-v8a")
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // The shared, app-agnostic connection layer. Exposes libpebble3 transitively (api).
    implementation(project(":gravel-core"))

    implementation(libs.coroutines.android)
    // libpebble3 leaves the Ktor HTTP engine to the consumer.
    implementation(libs.ktor.client.okhttp)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity)
}
