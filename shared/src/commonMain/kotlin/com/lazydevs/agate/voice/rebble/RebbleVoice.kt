package com.lazydevs.agate.voice.rebble

import androidx.compose.ui.text.intl.Locale
import co.touchlab.kermit.Logger
import com.lazydevs.agate.net.Http
import com.lazydevs.agate.util.KeyValueStore
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.appendPathSegments
import io.ktor.http.decodeURLPart
import io.rebble.libpebblecommon.voice.TranscriptionProvider
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.VoiceEncoderInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Dictation through a Rebble subscription, which the user turns on and signs in to themselves.
 *
 * Signing in is Rebble's own boot flow: boot.rebble.io hands back a
 * `pebble://custom-boot-config-url/<boot config url>` link whose URL carries the account token.
 * The boot config lists one dictation endpoint per language, with the token in each host name.
 * That URL is a credential: it is kept in private storage and never logged.
 */
class RebbleVoice(
    private val store: KeyValueStore,
    /** "android" or "ios"; Rebble's boot config differs by platform. */
    private val platform: String,
    private val now: () -> Instant = { Clock.System.now() },
) : TranscriptionProvider {

    sealed interface State {
        data object SignedOut : State
        /** [hasVoice] is false for an account without a voice subscription. */
        data class SignedIn(val hasVoice: Boolean) : State
    }

    sealed interface SignInResult {
        data class Done(val hasVoice: Boolean) : SignInResult
        data object NotASignInLink : SignInResult
        data class Failed(val reason: String) : SignInResult
    }

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<State> = _state

    /** Accepts Rebble's pebble:// sign-in link, or the https boot config URL inside it. */
    suspend fun signIn(link: String): SignInResult {
        val bootUrl = bootUrlFrom(link) ?: return SignInResult.NotASignInLink
        val voice = try {
            fetchVoice(bootUrl)
        } catch (e: Exception) {
            log.w { "Rebble boot config fetch failed: ${e::class.simpleName}" }
            return SignInResult.Failed(e.message ?: "network error")
        }
        store.putString(KEY_BOOT_URL, bootUrl)
        save(voice)
        _state.value = State.SignedIn(voice.languages.isNotEmpty())
        return SignInResult.Done(voice.languages.isNotEmpty())
    }

    fun signOut() {
        listOf(KEY_BOOT_URL, KEY_VOICE, KEY_FETCHED_AT).forEach { store.putString(it, null) }
        _state.value = State.SignedOut
    }

    override suspend fun canServeSession(): Boolean = _state.value == State.SignedIn(hasVoice = true)

    override suspend fun transcribe(encoderInfo: VoiceEncoderInfo, audioFrames: Flow<UByteArray>, isNotificationReply: Boolean): TranscriptionResult {
        if (encoderInfo !is VoiceEncoderInfo.Speex) return TranscriptionResult.Error("Rebble dictation needs Speex audio")
        val voice = currentVoice() ?: return TranscriptionResult.Error(NOT_SIGNED_IN)
        val language = pickLanguage(voice.languages, Locale.current.language, Locale.current.toLanguageTag())
            ?: return TranscriptionResult.Error(RebbleAsr.SUBSCRIPTION_REQUIRED)
        val host = language.endpoint.removePrefix("https://").removePrefix("http://").substringBefore('/')
        val result = RebbleAsr.transcribe(host, encoderInfo, language.fourCharLocale, audioFrames.toList().map { it.asByteArray() })
        // The service no longer knows this account: forget it rather than fail every time.
        if (result is TranscriptionResult.Error && result.message == RebbleAsr.SIGN_IN_REJECTED) signOut()
        return result
    }

    /** The stored voice config, refetched once a day as Rebble's own apps do. */
    private suspend fun currentVoice(): Voice? {
        val bootUrl = store.getString(KEY_BOOT_URL, null) ?: return null
        val fetchedAt = store.getLong(KEY_FETCHED_AT, 0)
        if (now().toEpochMilliseconds() - fetchedAt >= REFRESH.inWholeMilliseconds) {
            try {
                save(fetchVoice(bootUrl))
            } catch (e: Exception) {
                log.w { "Rebble boot config refresh failed; using the saved one" }
            }
        }
        return stored().also { _state.value = State.SignedIn(it?.languages?.isNotEmpty() == true) }
    }

    private suspend fun fetchVoice(bootUrl: String): Voice =
        json.decodeFromString<BootConfig>(Http.get(bootConfigRequestUrl(bootUrl, platform, Locale.current.toLanguageTag()))).config.voice ?: Voice()

    private fun save(voice: Voice) {
        store.putString(KEY_VOICE, json.encodeToString(Voice.serializer(), voice))
        store.putLong(KEY_FETCHED_AT, now().toEpochMilliseconds())
    }

    private fun stored(): Voice? = store.getString(KEY_VOICE, null)?.let {
        try {
            json.decodeFromString<Voice>(it)
        } catch (e: Exception) {
            null
        }
    }

    private fun initialState(): State =
        if (store.getString(KEY_BOOT_URL, null) == null) State.SignedOut else State.SignedIn(stored()?.languages?.isNotEmpty() == true)

    @Serializable
    data class BootConfig(val config: Config)

    @Serializable
    data class Config(val voice: Voice? = null)

    @Serializable
    data class Voice(val languages: List<Language> = emptyList())

    @Serializable
    data class Language(
        val endpoint: String,
        @SerialName("four_char_locale") val fourCharLocale: String,
    )

    companion object {
        const val SIGN_IN_PAGE = "https://boot.rebble.io"
        const val NOT_SIGNED_IN = "Not signed in to Rebble"
        private const val LINK_PREFIX = "pebble://custom-boot-config-url/"
        private val REFRESH = 24.hours
        private const val KEY_BOOT_URL = "rebble_boot_url"
        private const val KEY_VOICE = "rebble_voice"
        private const val KEY_FETCHED_AT = "rebble_voice_fetched_at"
        private val log = Logger.withTag("AgateRebble")
        private val json = Json { ignoreUnknownKeys = true }

        /** The https boot config URL from Rebble's sign-in link; null for anything else. */
        fun bootUrlFrom(link: String): String? {
            val trimmed = link.trim()
            val url = if (trimmed.startsWith(LINK_PREFIX, ignoreCase = true)) {
                trimmed.substring(LINK_PREFIX.length).decodeURLPart()
            } else {
                trimmed
            }
            val parsed = try {
                Url(url)
            } catch (e: Exception) {
                return null
            }
            if (parsed.protocol.name != "https" || parsed.host.isBlank()) return null
            if (parsed.parameters["access_token"].isNullOrBlank()) return null
            return url
        }

        /** Rebble's boot config wants the platform in the path on Android, and the locale always. */
        fun bootConfigRequestUrl(bootUrl: String, platform: String, languageTag: String): String =
            URLBuilder(bootUrl).apply {
                if (platform == "android") appendPathSegments("android", "v3", "999")
                parameters.append("locale", languageTag)
                parameters.append("app_version", "v9.9.9")
            }.buildString()

        /**
         * The endpoint for the phone's language: an exact region match, then any of that language,
         * then Rebble's automatic one, then the first.
         */
        fun pickLanguage(languages: List<Language>, language: String, languageTag: String): Language? {
            if (languages.isEmpty()) return null
            val auto = languages.firstOrNull { it.fourCharLocale.equals("Auto", ignoreCase = true) }
            val code = language.lowercase()
            val matches = languages.filter { it.fourCharLocale.lowercase().let { l -> l.startsWith("${code}_") || l.startsWith("$code-") } }
            val tag = languageTag.lowercase().replace('-', '_')
            return matches.firstOrNull { it.fourCharLocale.lowercase().replace('-', '_') == tag }
                ?: matches.firstOrNull() ?: auto ?: languages.first()
        }
    }
}
