package com.lazydevs.agate.voice

import com.lazydevs.agate.voice.rebble.RebbleVoice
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
) : TranscriptionProvider {

    private fun engine(): TranscriptionProvider = if (chosen() == SpeechRecognizers.REBBLE) rebble else phone

    // A Rebble pick that can't serve (signed out, no subscription) still takes the session, so the
    // watch shows why instead of silently using another service.
    override suspend fun canServeSession(): Boolean = if (engine() === rebble) true else phone.canServeSession()

    override suspend fun transcribe(encoderInfo: VoiceEncoderInfo, audioFrames: Flow<UByteArray>, isNotificationReply: Boolean): TranscriptionResult =
        engine().transcribe(encoderInfo, audioFrames, isNotificationReply)
}
