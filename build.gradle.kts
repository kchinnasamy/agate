plugins {
    alias(libs.plugins.android.application) apply false
    // Puts Kotlin Gradle plugin 2.4.21 on the build classpath so AGP's built-in Kotlin
    // matches libpebble3's compiler/stdlib. Not applied to any module directly.
    alias(libs.plugins.kotlin.android) apply false
}
