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

// DEV sourcing of libpebble3 — composite build against the monorepo checkout.
// libpebble3 is only published to a private GitHub Packages registry, so for local
// development we consume it directly from source via dependency substitution.
// RELEASE packaging (vendoring the GPLv3 library modules) is a separate milestone.
includeBuild("../mobileapp") {
    dependencySubstitution {
        substitute(module("io.rebble:libpebble3")).using(project(":libpebble3"))
    }
}
