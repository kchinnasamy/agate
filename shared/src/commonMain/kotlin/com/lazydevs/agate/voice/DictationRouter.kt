package com.lazydevs.agate.voice

import com.lazydevs.agate.voice.rebble.RebbleVoice
import com.lazydevs.agate.voice.whisper.WhisperModels
import io.rebble.libpebblecommon.voice.TranscriptionProvider
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.VoiceEncoderInfo
import kotlinx.coroutines.flow.Flow

/**
 * Sends each dictation to the engine the user picked: Rebble only when they chose it themselves,
 * otherwise the phone's recognizer (its default, or one picked by name).
 */
class DictationRouter(
    private val chosen: () -> String?,
    private val phone: TranscriptionProvider,
    private val rebble: RebbleVoice,
    /** Agate's own Whisper; null where it isn't built in. */
    private val whisper: TranscriptionProvider? = null,
) : TranscriptionProvider {

    private fun engine(): TranscriptionProvider {
        val choice = chosen()
        return when {
            choice == SpeechRecognizers.REBBLE -> rebble
            whisper != null && WhisperModels.modelIdOf(choice) != null -> whisper
            else -> phone
        }
    }

    // A Rebble or on-device pick that can't serve (signed out, model deleted) still takes the
    // session, so the watch shows why instead of silently using another service.
    override suspend fun canServeSession(): Boolean = engine().let { if (it === phone) phone.canServeSession() else true }

    override suspend fun transcribe(encoderInfo: VoiceEncoderInfo, audioFrames: Flow<UByteArray>, isNotificationReply: Boolean): TranscriptionResult =
        engine().transcribe(encoderInfo, audioFrames, isNotificationReply)
}
