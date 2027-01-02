package com.lazydevs.agate.voice

import android.content.Context

/** Remembers that the user turned dictation on, so it can be restored after a reboot or update. */
class VoicePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("voice", Context.MODE_PRIVATE)

    var dictationWanted: Boolean
        get() = prefs.getBoolean(KEY_WANTED, false)
        set(value) = prefs.edit().putBoolean(KEY_WANTED, value).apply()

    /** The recognizer picked by name (a flattened ComponentName); null for the phone's default. */
    var recognizer: String?
        get() = prefs.getString(KEY_RECOGNIZER, null)
        set(value) = prefs.edit().putString(KEY_RECOGNIZER, value).apply()

    private companion object {
        const val KEY_WANTED = "dictation_wanted"
        const val KEY_RECOGNIZER = "recognizer"
    }
}
