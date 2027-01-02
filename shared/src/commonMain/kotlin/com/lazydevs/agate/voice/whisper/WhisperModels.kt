package com.lazydevs.agate.voice.whisper

import co.touchlab.kermit.Logger
import com.lazydevs.agate.core.voice.WhisperModelFile
import com.lazydevs.agate.net.Http
import com.lazydevs.agate.util.Sha256
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.io.buffered
import kotlinx.io.readByteArray
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/** A Whisper model Agate offers for on-device dictation. */
data class WhisperModel(
    val id: String,
    val fileName: String,
    val bytes: Long,
    val sha256: String,
    /** "en" for an English-only model, "auto" for a multilingual one. */
    val language: String,
    /** Too slow for the watch's time limit on older phones, so the screen says so. */
    val slow: Boolean = false,
)

sealed interface ModelState {
    data object Missing : ModelState
    /** [progress] is 0 to 1, or null while the size is unknown. */
    data class Downloading(val progress: Float?) : ModelState
    data object Ready : ModelState
    data class Failed(val reason: String) : ModelState
}

/**
 * The on-device models: downloaded on request from whisper.cpp's repository, checked against
 * their SHA-256, and kept in [directory] until deleted.
 */
class WhisperModels(private val directory: Path, private val scope: CoroutineScope) {
    private val _states = MutableStateFlow(
        CATALOG.associate { it.id to initialState(it) } +
            (IMPORTED to if (SystemFileSystem.exists(Path(directory, IMPORTED_FILE))) ModelState.Ready else ModelState.Missing),
    )
    val states: StateFlow<Map<String, ModelState>> = _states
    private val jobs = mutableMapOf<String, Job>()

    fun download(id: String) {
        val model = CATALOG.firstOrNull { it.id == id } ?: return
        if (jobs[id]?.isActive == true) return
        jobs[id] = scope.launch {
            set(id, ModelState.Downloading(0f))
            val partial = Path(directory, model.fileName + ".part")
            try {
                val hash = Sha256()
                var received = 0L
                var lastShown = -1
                Http.download(URL + model.fileName, partial) { buffer, n, length ->
                    hash.update(buffer, 0, n)
                    received += n
                    val total = length ?: model.bytes
                    val percent = (received * 100 / total).toInt()
                    if (percent != lastShown) {
                        lastShown = percent
                        set(id, ModelState.Downloading((received.toFloat() / total).coerceIn(0f, 1f)))
                    }
                }
                if (hash.hex() != model.sha256) {
                    SystemFileSystem.delete(partial, mustExist = false)
                    set(id, ModelState.Failed(CORRUPT))
                    return@launch
                }
                SystemFileSystem.atomicMove(partial, file(model))
                set(id, ModelState.Ready)
            } catch (e: kotlinx.coroutines.CancellationException) {
                SystemFileSystem.delete(partial, mustExist = false)
                set(id, ModelState.Missing)
                throw e
            } catch (e: Exception) {
                log.w(e) { "model download failed" }
                SystemFileSystem.delete(partial, mustExist = false)
                set(id, ModelState.Failed(e.message ?: "download failed"))
            }
        }
    }

    fun cancel(id: String) {
        jobs.remove(id)?.cancel()
    }

    fun delete(id: String) {
        if (id == IMPORTED) {
            SystemFileSystem.delete(Path(directory, IMPORTED_FILE), mustExist = false)
            set(IMPORTED, ModelState.Missing)
            return
        }
        val model = CATALOG.firstOrNull { it.id == id } ?: return
        cancel(id)
        try {
            SystemFileSystem.delete(file(model), mustExist = false)
        } catch (e: Exception) {
            log.w(e) { "model delete failed" }
        }
        set(id, ModelState.Missing)
    }

    /**
     * Takes a model file the user picked (already copied into app storage). False when it isn't a
     * Whisper model: those start with ggml's magic, "lmgg" on disk, or GGUF's.
     */
    fun import(picked: Path): Boolean {
        val header = try {
            SystemFileSystem.source(picked).buffered().use { it.readByteArray(4) }
        } catch (e: Exception) {
            return false
        }
        val magic = header.decodeToString()
        if (magic != "lmgg" && magic != "GGUF") {
            SystemFileSystem.delete(picked, mustExist = false)
            return false
        }
        SystemFileSystem.createDirectories(directory)
        SystemFileSystem.atomicMove(picked, Path(directory, IMPORTED_FILE))
        set(IMPORTED, ModelState.Ready)
        return true
    }

    /** The imported model's size, or null when there is none. */
    fun importedBytes(): Long? = SystemFileSystem.metadataOrNull(Path(directory, IMPORTED_FILE))?.size

    /** The model file for dictation, or null when [id] isn't downloaded. */
    fun fileFor(id: String): WhisperModelFile? {
        if (id == IMPORTED) {
            val path = Path(directory, IMPORTED_FILE)
            // The native side uses English for an English-only model.
            return if (SystemFileSystem.exists(path)) WhisperModelFile(path.toString(), "auto") else null
        }
        val model = CATALOG.firstOrNull { it.id == id } ?: return null
        val path = file(model)
        return if (SystemFileSystem.exists(path)) WhisperModelFile(path.toString(), model.language) else null
    }

    private fun file(model: WhisperModel) = Path(directory, model.fileName)

    private fun initialState(model: WhisperModel): ModelState =
        if (SystemFileSystem.exists(file(model))) ModelState.Ready else ModelState.Missing

    private fun set(id: String, state: ModelState) = _states.update { it + (id to state) }

    companion object {
        /** whisper.cpp's own model repository, the one its tools download from. */
        private const val URL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/"
        const val CORRUPT = "The download was damaged; try again"
        private val log = Logger.withTag("AgateWhisper")

        /** Quantised tiny and base models: small enough to download on a phone and fast enough for the watch's time limit. */
        val CATALOG = listOf(
            WhisperModel("tiny.en", "ggml-tiny.en-q5_1.bin", 32_166_155, "c77c5766f1cef09b6b7d47f21b546cbddd4157886b3b5d6d4f709e91e66c7c2b", "en"),
            WhisperModel("base.en", "ggml-base.en-q5_1.bin", 59_721_011, "4baf70dd0d7c4247ba2b81fafd9c01005ac77c2f9ef064e00dcf195d0e2fdd2f", "en"),
            WhisperModel("base", "ggml-base-q5_1.bin", 59_707_625, "422f1ae452ade6f30a004d7e5c6a43195e4433bc370bf23fac9cc591f01a8898", "auto"),
            WhisperModel("small.en", "ggml-small.en-q5_1.bin", 190_098_681, "bfdff4894dcb76bbf647d56263ea2a96645423f1669176f4844a1bf8e478ad30", "en", slow = true),
            WhisperModel("small", "ggml-small-q5_1.bin", 190_085_487, "ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb", "auto", slow = true),
        )

        /** The id of a model file the user imported; one at a time, replaced by the next. */
        const val IMPORTED = "imported"
        private const val IMPORTED_FILE = "imported.bin"

        /** The [com.lazydevs.agate.voice.SpeechRecognizers.chosen] id for a model. */
        fun choiceId(modelId: String) = "whisper:$modelId"

        fun modelIdOf(choice: String?): String? = choice?.takeIf { it.startsWith("whisper:") }?.removePrefix("whisper:")
    }
}
