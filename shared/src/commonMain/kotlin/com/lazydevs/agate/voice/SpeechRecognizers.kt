package com.lazydevs.agate.voice

import kotlinx.coroutines.flow.StateFlow

/** A speech recognizer installed on the phone that dictation can use, such as Wristotle's Whisper. */
data class RecognizerOption(val id: String, val name: String)

/** Which recognizer turns watch dictation into text: the phone's default, or one picked by name. */
interface SpeechRecognizers {
    /** The phone's default recognizer, or null when none is set. */
    val defaultName: String?

    /** Recognizers installed on the phone that Agate can use directly, whatever the default is. */
    fun installed(): List<RecognizerOption>

    /** The picked recognizer's id; null means the phone's default. */
    val chosen: StateFlow<String?>

    fun choose(id: String?)

    companion object {
        /** The [chosen] id for Rebble's subscription dictation. */
        const val REBBLE = "rebble"
    }
}
