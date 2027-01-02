package com.lazydevs.agate.testing

import com.lazydevs.agate.util.KeyValueStore

class MemoryKeyValueStore : KeyValueStore {
    val values = mutableMapOf<String, Any?>()
    override fun getBoolean(key: String, default: Boolean) = values[key] as? Boolean ?: default
    override fun getInt(key: String, default: Int) = values[key] as? Int ?: default
    override fun getLong(key: String, default: Long) = values[key] as? Long ?: default
    override fun getString(key: String, default: String?) = values[key] as? String ?: default
    override fun putBoolean(key: String, value: Boolean) { values[key] = value }
    override fun putInt(key: String, value: Int) { values[key] = value }
    override fun putLong(key: String, value: Long) { values[key] = value }
    override fun putString(key: String, value: String?) { values[key] = value }
}

/** libpebble3 keeps this constructor internal; tests reach it the JVM way. */
fun speexInfo(): io.rebble.libpebblecommon.voice.VoiceEncoderInfo =
    io.rebble.libpebblecommon.voice.VoiceEncoderInfo.Speex::class.java.declaredConstructors.first()
        .apply { isAccessible = true }
        .newInstance(16000L, "1.2rc1", 12800, 4, 320) as io.rebble.libpebblecommon.voice.VoiceEncoderInfo
