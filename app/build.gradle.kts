import java.util.Properties

plugins {
    alias(libs.plugins.android.application) // AGP 9 provides built-in Kotlin
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization) // Navigation 3 back-stack keys are @Serializable
}

// `./gradlew assembleRelease -Pagate.localRelease=true` signs the release build with the debug
// key so the shrunk build can be installed over a debug install for testing. Real releases are
// signed by F-Droid / the release pipeline, never with a key in this repo.
val localRelease = providers.gradleProperty("agate.localRelease").orNull == "true"

// Release signing. In order of precedence:
//   1. Environment variables (CI decodes the base64 keystore secret into a temp file).
//   2. keystore.properties in the project root (gitignored, for local release builds).
//   3. None: with -Pagate.localRelease=true the release build falls back to the debug key for
//      smoke tests; otherwise it is left unsigned (what F-Droid wants, it signs itself).
val releaseSigning: Map<String, String>? = run {
    val env = listOf("AGATE_KEYSTORE_FILE", "AGATE_KEYSTORE_PASSWORD", "AGATE_KEY_ALIAS", "AGATE_KEY_PASSWORD").map(System::getenv)
    if (env.all { it != null }) {
        mapOf("storeFile" to env[0]!!, "storePassword" to env[1]!!, "keyAlias" to env[2]!!, "keyPassword" to env[3]!!)
    } else {
        val local = rootProject.file("keystore.properties")
        if (local.exists()) {
            val props = Properties().apply { local.inputStream().use { load(it) } }
            listOf("storeFile", "storePassword", "keyAlias", "keyPassword").associateWith { props.getProperty(it) ?: error("keystore.properties: missing $it") }
        } else null
    }
}

android {
    namespace = "com.lazydevs.agate"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.lazydevs.agate"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 30
        versionName = "0.5.24"
        ndk {
            //noinspection ChromeOsAbiSupport
            abiFilters += setOf("arm64-v8a")
        }
    }

    buildFeatures {
        compose = true
    }

    signingConfigs {
        releaseSigning?.let { cfg ->
            create("release") {
                storeFile = file(cfg.getValue("storeFile"))
                storePassword = cfg.getValue("storePassword")
                keyAlias = cfg.getValue("keyAlias")
                keyPassword = cfg.getValue("keyPassword")
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = when {
                releaseSigning != null -> signingConfigs.getByName("release")
                localRelease -> signingConfigs.getByName("debug")
                else -> null
            }
        }
    }

    testOptions {
        // Android framework classes (IntentSender, Log) are stubs on the JVM; make them inert.
        unitTests.isReturnDefaultValues = true
        // Robolectric screenshot tests need the merged resources (Compose strings and fonts).
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/versions/9/OSGI-INF/MANIFEST.MF")
        // Reproducible builds: every .so comes prebuilt from a Maven artifact, and AGP strips
        // them on macOS but not on Linux. Packaging them as shipped gives the same APK on both.
        jniLibs.keepDebugSymbols += "**/*.so"
    }

    // Reproducible builds: F-Droid rejects the encrypted dependency list AGP adds to the
    // APK signing block, and it would differ between F-Droid's build and ours anyway.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // The shared, app-agnostic connection layer. Exposes libpebble3 transitively (api).
    implementation(project(":agate-core"))
    implementation(project(":shared"))
    implementation(project(":whisper"))

    implementation(libs.coroutines.android)
    // libpebble3 leaves the Ktor HTTP engine to the consumer.
    implementation(libs.ktor.client.okhttp)

    implementation(libs.androidx.core.ktx)
    compileOnly(libs.koin.core) // supertype of libpebble3's PKJSApp; libpebble3 ships it at runtime
    implementation(libs.kermit)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity)

    // UI: Jetpack Compose + Material 3 (Android app module only; :agate-core stays UI-free).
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

    testImplementation(libs.kotlinx.datetime)
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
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
