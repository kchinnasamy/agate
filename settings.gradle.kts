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

rootProject.name = "gravel"

include(":app")

// libpebble3 is sourced from the pinned submodule at libs/libpebble (a fork of
// coredevices/mobileapp trimmed to just the libpebble3 modules on its `gravel` branch),
// consumed via a Gradle composite build with dependency substitution — the same pattern
// microPebble uses. Update it with: git submodule update --remote libs/libpebble.
includeBuild("libs/libpebble") {
    dependencySubstitution {
        substitute(module("io.rebble:libpebble3")).using(project(":libpebble3"))
    }
}
