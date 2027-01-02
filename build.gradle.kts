plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    // Kotlin Multiplatform (KGP 2.4.21) on the classpath: used by :agate-core, and it also
    // supplies the Kotlin that AGP's built-in Kotlin uses for :app (matches libpebble3).
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
}
