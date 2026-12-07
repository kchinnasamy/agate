plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

kotlin {
    android {
        namespace = "com.lazydevs.agate.core"
        compileSdk = libs.versions.compileSdk.get().toInt()
        minSdk = libs.versions.minSdk.get().toInt()
        withHostTestBuilder {}
    }

    // AgateCore.framework for the iOS app (ios/). The arm64 device slice also runs on Apple
    // Silicon Macs as a "Designed for iPad" app, which is how it is tested against a real watch.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "AgateCore"
            isStatic = true
        }
    }

    sourceSets {
        all {
            languageSettings {
                optIn("kotlin.ExperimentalUnsignedTypes")
                optIn("kotlin.uuid.ExperimentalUuidApi")
                optIn("kotlinx.coroutines.FlowPreview")
                optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
            }
        }
        commonMain.dependencies {
            // Substituted to the libpebble3 project in the composite build (see settings.gradle.kts).
            api("io.rebble:libpebble3")
            implementation(libs.coroutines.core)
        }
        iosMain.dependencies {
            // The iOS transcriber logs through Kermit so its lines reach the exported log file.
            implementation(libs.kermit)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlin.test.junit)
            implementation(libs.coroutines.test)
        }
    }
}
