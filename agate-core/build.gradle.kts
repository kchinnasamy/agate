plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

kotlin {
    android {
        namespace = "com.lazydevs.agate.core"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
        }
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
        // On-device dictation: whisper.cpp and Agate's C core (native/), built for this SDK.
        val sdk = if (target.name == "iosArm64") "iphoneos" else "iphonesimulator"
        val whisperOut = layout.buildDirectory.dir("whisper/${target.name}").get().asFile
        val buildWhisper = tasks.register<Exec>("buildWhisper${target.name.replaceFirstChar { it.uppercase() }}") {
            val native = rootProject.file("native")
            inputs.dir(native.resolve("agate_whisper"))
            inputs.file(native.resolve("build-ios.sh"))
            inputs.property("whisperCommit", providers.exec { commandLine("git", "-C", native.resolve("whisper.cpp").path, "rev-parse", "HEAD") }.standardOutput.asText)
            outputs.file(whisperOut.resolve("libagate_whisper_all.a"))
            commandLine("bash", native.resolve("build-ios.sh").path, sdk, whisperOut.path)
        }
        target.compilations.getByName("main").cinterops.create("agateWhisper") {
            definitionFile.set(file("src/nativeInterop/cinterop/agateWhisper.def"))
            includeDirs(rootProject.file("native/agate_whisper"))
            extraOpts("-libraryPath", whisperOut.path)
        }
        tasks.named("cinteropAgateWhisper${target.name.replaceFirstChar { it.uppercase() }}") { dependsOn(buildWhisper) }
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
            // Logs through Kermit so its lines reach the exported log file.
            implementation(libs.kermit)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlin.test.junit)
            implementation(libs.coroutines.test)
        }
    }
}
