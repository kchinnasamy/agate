pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://jitpack.io") }
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "agate"

include(":app")
include(":agate-core")
include(":shared")
include(":whisper")

// libpebble3 is sourced from the pinned submodule at libs/libpebble3 (a fork of
// coredevices/mobileapp trimmed to just the libpebble3 modules on its `agate` branch),
// consumed via a Gradle composite build with dependency substitution — the same pattern
// microPebble uses. Update it with: git submodule update --remote libs/libpebble3.
includeBuild("libs/libpebble3") {
    dependencySubstitution {
        substitute(module("io.rebble:libpebble3")).using(project(":libpebble3"))
    }
}
