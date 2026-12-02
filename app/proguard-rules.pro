# Gravel release (R8) rules. libpebble3's own consumer rules are applied automatically
# through the composite build; these cover the host app and what libpebble3 expects of it.

# Readable stack traces in bug reports matter more than a few hundred KB; shrink + optimise,
# but keep names and line numbers (same trade-off as microPebble).
-dontobfuscate
-keepattributes SourceFile,LineNumberTable

# What the Core Devices app keeps for libpebble3 (Room/SQLite are opened reflectively,
# AppType is persisted by name, native methods are looked up by signature).
-keep class androidx.sqlite.** { *; }
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class io.rebble.libpebblecommon.locker.AppType { *; }
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# kotlinx.serialization: Navigation 3 back-stack keys are @Serializable objects.
-keepclassmembers @kotlinx.serialization.Serializable class com.lazydevs.gravel.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

# Ktor / OkHttp optional integrations that are not on the classpath.
-dontwarn org.slf4j.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
