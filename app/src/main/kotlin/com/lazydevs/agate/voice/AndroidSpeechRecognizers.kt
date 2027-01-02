package com.lazydevs.agate.voice

import android.content.ComponentName
import android.content.Context
import com.lazydevs.agate.core.voice.RecognizerCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Lists the phone's recognition services; the pick is kept in [VoicePreferences]. */
class AndroidSpeechRecognizers(private val context: Context, private val preferences: VoicePreferences) : SpeechRecognizers {

    override val defaultName: String?
        get() = RecognizerCatalog.default(context)?.let { RecognizerCatalog.label(context, it) }

    override fun installed(): List<RecognizerOption> =
        RecognizerCatalog.installed(context).map { (component, name) -> RecognizerOption(component.flattenToString(), name) }

    private val _chosen = MutableStateFlow(preferences.recognizer)
    override val chosen: StateFlow<String?> = _chosen

    override fun choose(id: String?) {
        preferences.recognizer = id
        _chosen.value = id
    }

    /** For the transcriber: the picked recognizer, or null for the phone's default. */
    fun chosenComponent(): ComponentName? = _chosen.value?.let(ComponentName::unflattenFromString)
}
