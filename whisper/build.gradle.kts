// On-device dictation for Android: whisper.cpp and Agate's C core (native/), built from source.
// The build flags keep the .so files byte-identical across machines, which F-Droid needs; they
// follow the Wristotle companion's, where each was found necessary.
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.lazydevs.agate.whisper"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    ndkVersion = "30.0.14904198"

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        ndk { abiFilters += "arm64-v8a" }
        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++17"
                // Strip absolute build paths from __FILE__ strings, in C as well as C++.
                listOf(rootDir, projectDir).forEach {
                    cppFlags += "-ffile-prefix-map=$it=."
                    cFlags += "-ffile-prefix-map=$it=."
                }
                arguments += listOf(
                    // One library: whisper.cpp and ggml linked in statically, with only the parts
                    // of the C++ runtime they use (a shared libc++ alone would add 9 MB).
                    "-DANDROID_STL=c++_static",
                    "-DBUILD_SHARED_LIBS=OFF",
                    "-DANDROID_ARM_NEON=ON",
                    // OpenMP embeds absolute paths that no prefix map rewrites.
                    "-DGGML_OPENMP=OFF",
                    // Strip at link time: AGP's own strip step misses these on Linux, and
                    // debug info carries the NDK's absolute path.
                    "-DCMAKE_SHARED_LINKER_FLAGS=-Wl,--build-id=none -Wl,--strip-all",
                    "-DCMAKE_MODULE_LINKER_FLAGS=-Wl,--build-id=none -Wl,--strip-all",
                    "-DCMAKE_EXE_LINKER_FLAGS=-Wl,--build-id=none",
                )
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}

dependencies {
    implementation(project(":agate-core"))
}
