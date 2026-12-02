plugins {
    alias(libs.plugins.android.application) // AGP 9 provides built-in Kotlin
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization) // Navigation 3 back-stack keys are @Serializable
}

// `./gradlew assembleRelease -Pgravel.localRelease=true` signs the release build with the debug
// key so the shrunk build can be installed over a debug install for testing. Real releases are
// signed by F-Droid / the release pipeline, never with a key in this repo.
val localRelease = providers.gradleProperty("gravel.localRelease").orNull == "true"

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

    buildFeatures {
        compose = true
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (localRelease) signingConfig = signingConfigs.getByName("debug")
        }
    }

    testOptions {
        // Android framework classes (IntentSender, Log) are stubs on the JVM; make them inert.
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/versions/9/OSGI-INF/MANIFEST.MF")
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
    compileOnly(libs.koin.core) // supertype of libpebble3's PKJSApp; libpebble3 ships it at runtime
    implementation(libs.kermit)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity)

    // UI: Jetpack Compose + Material 3 (Android app module only; :gravel-core stays UI-free).
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.objenesis) // instantiates Android stub classes (IntentSender) for fakes
}

kotlin {
    compilerOptions {
        optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")
        optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
        optIn.add("kotlin.uuid.ExperimentalUuidApi")
        optIn.add("kotlinx.coroutines.FlowPreview")
    }
}
